package service;

import database.GuicheDao;
import database.SenhaDao;
import database.ServicoDao;
import dto.PainelDTO;
import dto.SenhaDTO;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import model.Guiche;
import model.Senha;
import model.Servico;

public class AtendimentoService {

    // Após 5 minutos aguardando, uma senha convencional ganha prioridade por tempo de espera
    public static final long TEMPO_MAXIMO_ESPERA_SEGUNDOS = 300L;

    private final ServicoDao servicoDao = new ServicoDao();
    private final GuicheDao guicheDao = new GuicheDao();
    private final SenhaDao senhaDao = new SenhaDao();

    public SenhaDTO emitirSenha(int servicoId, boolean prioritaria) throws Exception {
        Servico servico = servicoDao.buscarPorId(servicoId);
        if (servico == null) {
            throw new Exception("Serviço não encontrado.");
        }

        int sequencia = senhaDao.contarTotalPorServicoHoje(servicoId) + 1;
        String tipo = prioritaria ? "P" : "C";
        String codigo = String.format("%s-%s-%03d", tipo, servico.getSigla(), sequencia);

        int prioritariasNaFila = senhaDao.contarAguardandoAFrente(servicoId, true);
        int totalNaFila = senhaDao.contarAguardandoAFrente(servicoId, false);
        int convencionaisNaFila = Math.max(0, totalNaFila - prioritariasNaFila);

        int pessoasFrente;
        if (prioritaria) {
            int convencionaisAntes = Math.min(convencionaisNaFila, prioritariasNaFila / 2);
            pessoasFrente = prioritariasNaFila + convencionaisAntes;
        } else {
            int prioritariasQuePodemPassar = Math.min(prioritariasNaFila, 2 * (convencionaisNaFila + 1));
            pessoasFrente = convencionaisNaFila + prioritariasQuePodemPassar;
        }

        Senha novaSenha = new Senha();
        novaSenha.setCodigo(codigo);
        novaSenha.setServicoId(servicoId);
        novaSenha.setPrioritaria(prioritaria);
        novaSenha.setStatus("AGUARDANDO");

        senhaDao.inserir(novaSenha);

        SenhaDTO dto = new SenhaDTO();
        dto.setId(novaSenha.getId());
        dto.setCodigo(codigo);
        dto.setServicoNome(servico.getNome());
        dto.setPrioritaria(prioritaria);
        dto.setStatus("AGUARDANDO");
        dto.setRechamadas(0);
        dto.setPessoasFrente(pessoasFrente);
        return dto;
    }

    /**
     * Ordena a fila aguardando de um guichê aplicando:
     * 1) Ordem de chegada (dt_emissao) dentro de cada categoria;
     * 2) Critério de tempo máximo de espera (senhas convencionais acima de 5 min sobem para o topo);
     * 3) Proporção de até 2 prioritárias consecutivas para 1 convencional (colocando novas prioritárias
     *    após a senha convencional quando o ciclo de 2 prioritárias já foi atingido).
     */
    public List<SenhaDTO> listarFilaOrdenadaDoGuiche(int guicheId) throws Exception {
        Guiche guiche = guicheDao.buscarPorId(guicheId);
        if (guiche == null) {
            throw new Exception("Guichê não encontrado.");
        }

        int contador = guiche.getContadorPrioridadeConsecutiva();
        if (!senhaDao.possuiChamadaHoje(guicheId)) {
            contador = 0;
        }

        List<SenhaDTO> aguardando = senhaDao.listarAguardandoPorGuiche(guicheId);
        Deque<SenhaDTO> filaPrioritaria = new ArrayDeque<>();
        Deque<SenhaDTO> filaConvencional = new ArrayDeque<>();

        for (SenhaDTO s : aguardando) {
            if (s.isPrioritaria()) {
                filaPrioritaria.addLast(s);
            } else {
                filaConvencional.addLast(s);
            }
        }

        List<SenhaDTO> filaOrdenada = new ArrayList<>(aguardando.size());
        int simContador = contador;

        while (!filaPrioritaria.isEmpty() || !filaConvencional.isEmpty()) {
            SenhaDTO proxConvencional = filaConvencional.peekFirst();
            boolean convencionalExcedeuTempo = proxConvencional != null
                    && proxConvencional.getTempoEsperaSegundos() >= TEMPO_MAXIMO_ESPERA_SEGUNDOS;

            if (convencionalExcedeuTempo) {
                SenhaDTO escolhida = filaConvencional.pollFirst();
                escolhida.setPrioridadePorTempo(true);
                filaOrdenada.add(escolhida);
                simContador = 0;
            } else if (simContador < 2 && !filaPrioritaria.isEmpty()) {
                filaOrdenada.add(filaPrioritaria.pollFirst());
                simContador++;
            } else if (!filaConvencional.isEmpty()) {
                filaOrdenada.add(filaConvencional.pollFirst());
                simContador = 0;
            } else {
                filaOrdenada.add(filaPrioritaria.pollFirst());
                simContador = Math.min(2, simContador + 1);
            }
        }

        return filaOrdenada;
    }

    public SenhaDTO chamarProximaSenha(int guicheId) throws Exception {
        synchronized (AtendimentoService.class) {
            return selecionarEChamarSenha(guicheId);
        }
    }

    private SenhaDTO selecionarEChamarSenha(int guicheId) throws Exception {
        Guiche guiche = guicheDao.buscarPorId(guicheId);
        if (guiche == null) {
            throw new Exception("Guichê não encontrado.");
        }

        if (senhaDao.buscarAtivaDoGuiche(guicheId) != null) {
            throw new Exception("Este guichê já possui uma senha em atendimento ou chamada.");
        }

        int contador = guiche.getContadorPrioridadeConsecutiva();
        if (!senhaDao.possuiChamadaHoje(guicheId)) {
            contador = 0;
        }

        List<SenhaDTO> filaOrdenada = listarFilaOrdenadaDoGuiche(guicheId);
        if (filaOrdenada.isEmpty()) {
            return null;
        }

        SenhaDTO escolhida = filaOrdenada.get(0);

        if (escolhida.isPrioritaria()) {
            int novoContador = Math.min(2, contador + 1);
            guicheDao.atualizarContadorPrioridade(guicheId, novoContador);
        } else {
            guicheDao.atualizarContadorPrioridade(guicheId, 0);
        }

        senhaDao.registrarChamada(escolhida.getId(), guicheId);
        escolhida.setGuicheNumero(guiche.getNumero());
        escolhida.setStatus("CHAMADA");
        return escolhida;
    }

    public void rechamarSenha(int senhaId) throws Exception {
        senhaDao.rechamar(senhaId);
    }

    public void iniciarAtendimento(int senhaId) throws Exception {
        senhaDao.iniciarAtendimento(senhaId);
    }

    public void finalizarAtendimento(int senhaId, int guicheId) throws Exception {
        senhaDao.finalizarAtendimento(senhaId);
    }

    public void marcarAusente(int senhaId, int guicheId) throws Exception {
        senhaDao.marcarAusente(senhaId);
    }

    public PainelDTO obterPainel() throws Exception {
        return new PainelDTO(
                senhaDao.buscarUltimaChamada(),
                senhaDao.listarUltimasChamadas()
        );
    }
}