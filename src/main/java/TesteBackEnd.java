import database.ServicoDao;
import dto.PainelDTO;
import dto.SenhaDTO;
import java.util.List;
import model.Servico;
import service.AtendimentoService;

public class TesteBackEnd {
    public static void main(String[] args) {
        try {
            ServicoDao servicoDao = new ServicoDao();
            AtendimentoService service = new AtendimentoService();

            System.out.println("=== 1. SERVICOS NO BANCO ===");
            List<Servico> servicos = servicoDao.listarTodos();
            for (Servico s : servicos) {
                System.out.println(s.getId() + " - " + s.getNome() + " (" + s.getSigla() + ")");
            }

            System.out.println("\n=== 2. EMITINDO UMA SENHA ===");
            SenhaDTO nova = service.emitirSenha(1, true);
            System.out.println("Senha gerada: " + nova.getCodigo() + " | Pessoas na frente: " + nova.getPessoasFrente());

            System.out.println("\n=== 3. CHAMANDO NO GUICHE 1 ===");
            SenhaDTO chamada = service.chamarProximaSenha(1);
            if (chamada != null) {
                System.out.println("Senha chamada: " + chamada.getCodigo() + " | Guiche: " + chamada.getGuicheNumero());

                System.out.println("\n=== 4. CONSULTANDO PAINEL ===");
                PainelDTO painel = service.obterPainel();
                System.out.println("Atual no painel: " + painel.getSenhaAtual().getCodigo());

                // Finaliza no final para nao deixar o guiche 1 travado para os proximos testes
                service.finalizarAtendimento(chamada.getId(), 1);
                System.out.println("\nAtendimento finalizado com sucesso!");
            }

        } catch (Exception e) {
            System.out.println("Erro no teste: " + e.getMessage());
            e.printStackTrace();
        }
    }
}