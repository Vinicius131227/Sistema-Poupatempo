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

    // Limite de 300 segundos (5 min): senha convencional que passar disso sobe por tempo de espera
    public static final long TEMPO_MAXIMO_ESPERA_SEGUNDOS = 300L;

    // Camada DAO usada para acessar o PostgreSQL via JDBC
    private final ServicoDao servicoDao = new ServicoDao();
    private final GuicheDao guicheDao = new GuicheDao();
    private final SenhaDao senhaDao = new SenhaDao();

    public SenhaDTO emitirSenha(int servicoId, boolean prioritaria) throws Exception {
        // Valida se o serviço existe no banco antes de gerar senha
        Servico servico = servicoDao.buscarPorId(servicoId);
        if (servico == null) {
            throw new Exception("Serviço não encontrado.");
        }

        // Gera código no padrão [P|C]-[SIGLA]-[000] reiniciando a contagem no dia atual
        int sequencia = senhaDao.contarTotalPorServicoHoje(servicoId) + 1;
        String tipo = prioritaria ? "P" : "C";
        String codigo = String.format("%s-%s-%03d", tipo, servico.getSigla(), sequencia);

        // Conta quem está aguardando no mesmo serviço hoje para estimar pessoas à frente
        int prioritariasNaFila = senhaDao.contarAguardandoAFrente(servicoId, true);
        int totalNaFila = senhaDao.contarAguardandoAFrente(servicoId, false);
        int convencionaisNaFila = Math.max(0, totalNaFila - prioritariasNaFila);

        int pessoasFrente;
        if (prioritaria) {
            // Prioritária conta prioritárias à frente + convencionais intercaladas no fluxo 2:1
            int convencionaisAntes = Math.min(convencionaisNaFila, prioritariasNaFila / 2);
            pessoasFrente = prioritariasNaFila + convencionaisAntes;
        } else {
            // Convencional conta convencionais à frente + até 2 prioritárias por vaga convencional
            int prioritariasQuePodemPassar = Math.min(prioritariasNaFila, 2 * (convencionaisNaFila + 1));
            pessoasFrente = convencionaisNaFila + prioritariasQuePodemPassar;
        }

        // Cria entidade Model e grava no banco como AGUARDANDO
        Senha novaSenha = new Senha();
        novaSenha.setCodigo(codigo);
        novaSenha.setServicoId(servicoId);
        novaSenha.setPrioritaria(prioritaria);
        novaSenha.setStatus("AGUARDANDO");

        senhaDao.inserir(novaSenha);

        // Monta o DTO com os dados necessários para o comprovante do totem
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

    public List<SenhaDTO> listarFilaOrdenadaDoGuiche(int guicheId) throws Exception {
        Guiche guiche = guicheDao.buscarPorId(guicheId);
        if (guiche == null) {
            throw new Exception("Guichê não encontrado.");
        }

        // Recupera quantas prioritárias seguidas já saíram; zera se ainda não houve chamada hoje
        int contador = guiche.getContadorPrioridadeConsecutiva();
        if (!senhaDao.possuiChamadaHoje(guicheId)) {
            contador = 0;
        }

        // Busca senhas AGUARDANDO de hoje para os serviços do guichê e separa por tipo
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

        // Simula a chamada respeitando: 1) >= 5 min de espera, 2) até 2 prioritárias seguidas, 3) 1 convencional
        while (!filaPrioritaria.isEmpty() || !filaConvencional.isEmpty()) {
            SenhaDTO proxConvencional = filaConvencional.peekFirst();
            boolean convencionalExcedeuTempo = proxConvencional != null
                    && proxConvencional.getTempoEsperaSegundos() >= TEMPO_MAXIMO_ESPERA_SEGUNDOS;

            if (convencionalExcedeuTempo) {
                // Promove senha convencional que ultrapassou 5 minutos de espera
                SenhaDTO escolhida = filaConvencional.pollFirst();
                escolhida.setPrioridadePorTempo(true);
                filaOrdenada.add(escolhida);
                simContador = 0;
            } else if (simContador < 2 && !filaPrioritaria.isEmpty()) {
                // Permite até 2 senhas prioritárias consecutivas
                filaOrdenada.add(filaPrioritaria.pollFirst());
                simContador++;
            } else if (!filaConvencional.isEmpty()) {
                // Após 2 prioritárias (ou sem prioritárias), chama convencional e zera o contador
                filaOrdenada.add(filaConvencional.pollFirst());
                simContador = 0;
            } else {
                // Caso só restem senhas prioritárias na fila
                filaOrdenada.add(filaPrioritaria.pollFirst());
                simContador = Math.min(2, simContador + 1);
            }
        }

        return filaOrdenada;
    }

    public SenhaDTO chamarProximaSenha(int guicheId) throws Exception {
        // Sincroniza por classe para evitar que duas chamadas simultâneas capturem a mesma senha
        synchronized (AtendimentoService.class) {
            return selecionarEChamarSenha(guicheId);
        }
    }

    private SenhaDTO selecionarEChamarSenha(int guicheId) throws Exception {
        Guiche guiche = guicheDao.buscarPorId(guicheId);
        if (guiche == null) {
            throw new Exception("Guichê não encontrado.");
        }

        // Impede chamar nova senha se o guichê já tem senha CHAMADA ou EM ATENDIMENTO
        if (senhaDao.buscarAtivaDoGuiche(guicheId) != null) {
            throw new Exception("Este guichê já possui uma senha em atendimento ou chamada.");
        }

        int contador = guiche.getContadorPrioridadeConsecutiva();
        if (!senhaDao.possuiChamadaHoje(guicheId)) {
            contador = 0;
        }

        // Pega a primeira senha da fila já ordenada pelas regras de negócio
        List<SenhaDTO> filaOrdenada = listarFilaOrdenadaDoGuiche(guicheId);
        if (filaOrdenada.isEmpty()) {
            return null;
        }

        SenhaDTO escolhida = filaOrdenada.get(0);

        // Atualiza o contador de prioritárias consecutivas do guichê no banco
        if (escolhida.isPrioritaria()) {
            int novoContador = Math.min(2, contador + 1);
            guicheDao.atualizarContadorPrioridade(guicheId, novoContador);
        } else {
            guicheDao.atualizarContadorPrioridade(guicheId, 0);
        }

        // Marca senha como CHAMADA, vincula ao guichê e registra dt_chamada
        senhaDao.registrarChamada(escolhida.getId(), guicheId);
        escolhida.setGuicheNumero(guiche.getNumero());
        escolhida.setStatus("CHAMADA");
        return escolhida;
    }

    // Delegam as demais transições de estado e registro de horários para o SenhaDao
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

    // Monta o DTO do painel público com a última chamada e o histórico recente
    public PainelDTO obterPainel() throws Exception {
        return new PainelDTO(
                senhaDao.buscarUltimaChamada(),
                senhaDao.listarUltimasChamadas()
        );
    }
}