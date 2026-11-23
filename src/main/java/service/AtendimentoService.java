package service;

import database.GuicheDao;
import database.SenhaDao;
import database.ServicoDao;
import dto.PainelDTO;
import dto.SenhaDTO;
import java.util.ArrayList;
import java.util.List;
import model.Guiche;
import model.Senha;
import model.Servico;

public class AtendimentoService {

    private final ServicoDao servicoDao = new ServicoDao();
    private final GuicheDao guicheDao = new GuicheDao();
    private final SenhaDao senhaDao = new SenhaDao();

    public SenhaDTO emitirSenha(int servicoId, boolean prioritaria) throws Exception {
        Servico servico = servicoDao.buscarPorId(servicoId);
        if (servico == null) {
            throw new Exception("Serviço não encontrado.");
        }

        int sequencia = senhaDao.contarTotalPorServicoHoje(servicoId) + 1;
        String tipo = prioritaria ? "P" : "N";
        String codigo = String.format("%s-%s-%03d", tipo, servico.getSigla(), sequencia);

        int pessoasFrente = senhaDao.contarAguardandoAFrente(servicoId, prioritaria);

        Senha novaSenha = new Senha();
        novaSenha.setCodigo(codigo);
        novaSenha.setServicoId(servicoId);
        novaSenha.setPrioritaria(prioritaria);

        Senha salva = senhaDao.inserir(novaSenha);

        SenhaDTO dto = new SenhaDTO();
        dto.setId(salva.getId());
        dto.setCodigo(salva.getCodigo());
        dto.setServicoNome(servico.getNome());
        dto.setPrioritaria(prioritaria);
        dto.setStatus("AGUARDANDO");
        dto.setPessoasFrente(pessoasFrente);

        return dto;
    }

    public SenhaDTO chamarProximaSenha(int guicheId) throws Exception {
        Guiche guiche = guicheDao.buscarPorId(guicheId);
        if (guiche == null) {
            throw new Exception("Guichê não encontrado.");
        }

        SenhaDTO ativa = senhaDao.buscarAtivaDoGuiche(guicheId);
        if (ativa != null) {
            throw new Exception("Finalize ou encerre a senha atual antes de chamar outra.");
        }

        List<SenhaDTO> fila = senhaDao.listarAguardandoPorGuiche(guicheId);
        if (fila.isEmpty()) {
            return null;
        }

        SenhaDTO primeiraPrioritaria = null;
        SenhaDTO primeiraNormal = null;

        for (SenhaDTO s : fila) {
            if (s.isPrioritaria() && primeiraPrioritaria == null) {
                primeiraPrioritaria = s;
            } else if (!s.isPrioritaria() && primeiraNormal == null) {
                primeiraNormal = s;
            }
        }

        SenhaDTO escolhida;
        int contador = guiche.getContadorPrioridadeConsecutiva();

        // Regra de proporção: até 2 prioritárias seguidas para 1 normal
        if (contador < 2 && primeiraPrioritaria != null) {
            escolhida = primeiraPrioritaria;
            guicheDao.atualizarContadorPrioridade(guicheId, contador + 1);
        } else if (primeiraNormal != null) {
            escolhida = primeiraNormal;
            guicheDao.atualizarContadorPrioridade(guicheId, 0);
        } else {
            escolhida = primeiraPrioritaria;
            guicheDao.atualizarContadorPrioridade(guicheId, contador + 1);
        }

        senhaDao.registrarChamada(escolhida.getId(), guicheId);
        guicheDao.atualizarOcupado(guicheId, true);

        return senhaDao.buscarAtivaDoGuiche(guicheId);
    }

    public void rechamarSenha(int senhaId) throws Exception {
        senhaDao.rechamar(senhaId);
    }

    public void iniciarAtendimento(int senhaId) throws Exception {
        senhaDao.iniciarAtendimento(senhaId);
    }

    public void finalizarAtendimento(int senhaId, int guicheId) throws Exception {
        senhaDao.finalizarOuAusente(senhaId, "FINALIZADA");
        guicheDao.atualizarOcupado(guicheId, false);
    }

    public void marcarAusente(int senhaId, int guicheId) throws Exception {
        senhaDao.finalizarOuAusente(senhaId, "AUSENTE");
        guicheDao.atualizarOcupado(guicheId, false);
    }

    public PainelDTO obterPainel() throws Exception {
        List<SenhaDTO> chamadas = senhaDao.listarUltimasChamadas(5);
        SenhaDTO atual = null;
        List<SenhaDTO> anteriores = new ArrayList<>();

        if (!chamadas.isEmpty()) {
            atual = chamadas.get(0);
            for (int i = 1; i < chamadas.size(); i++) {
                anteriores.add(chamadas.get(i));
            }
        }

        return new PainelDTO(atual, anteriores);
    }
}