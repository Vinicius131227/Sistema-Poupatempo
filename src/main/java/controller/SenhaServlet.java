package controller;

import com.google.gson.Gson;
import dto.SenhaDTO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import service.AtendimentoService;

@WebServlet("/api/senhas")
public class SenhaServlet extends HttpServlet {

    private final AtendimentoService service = new AtendimentoService();
    private final Gson gson = new Gson();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json; charset=UTF-8");
        String acao = req.getParameter("acao");

        try {
            if ("emitir".equals(acao)) {
                int servicoId = Integer.parseInt(req.getParameter("servicoId"));
                boolean prioritaria = Boolean.parseBoolean(req.getParameter("prioritaria"));
                SenhaDTO emitida = service.emitirSenha(servicoId, prioritaria);
                resp.getWriter().write(gson.toJson(emitida));

            }
            else if ("chamar".equals(acao)) {
                int guicheId = Integer.parseInt(req.getParameter("guicheId"));
                SenhaDTO chamada = service.chamarProximaSenha(guicheId);

                if (chamada == null) {
                    Map<String, String> aviso = new HashMap<>();
                    aviso.put("mensagem", "Não há senhas aguardando na fila deste guichê.");
                    resp.getWriter().write(gson.toJson(aviso));
                } else {
                    resp.getWriter().write(gson.toJson(chamada));
                }

            }
            else if ("rechamar".equals(acao)) {
                int senhaId = Integer.parseInt(req.getParameter("senhaId"));
                service.rechamarSenha(senhaId);
                Map<String, String> ok = new HashMap<>();
                ok.put("status", "ok");
                resp.getWriter().write(gson.toJson(ok));

            }
            else if ("iniciar".equals(acao)) {
                int senhaId = Integer.parseInt(req.getParameter("senhaId"));
                service.iniciarAtendimento(senhaId);
                Map<String, String> ok = new HashMap<>();
                ok.put("status", "ok");
                resp.getWriter().write(gson.toJson(ok));

            }
            else if ("finalizar".equals(acao)) {
                int senhaId = Integer.parseInt(req.getParameter("senhaId"));
                int guicheId = Integer.parseInt(req.getParameter("guicheId"));
                service.finalizarAtendimento(senhaId, guicheId);
                Map<String, String> ok = new HashMap<>();
                ok.put("status", "ok");
                resp.getWriter().write(gson.toJson(ok));

            } 
            else if ("ausente".equals(acao)) {
                int senhaId = Integer.parseInt(req.getParameter("senhaId"));
                int guicheId = Integer.parseInt(req.getParameter("guicheId"));
                service.marcarAusente(senhaId, guicheId);
                Map<String, String> ok = new HashMap<>();
                ok.put("status", "ok");
                resp.getWriter().write(gson.toJson(ok));

            }
            else {
                resp.setStatus(400);
                Map<String, String> erro = new HashMap<>();
                erro.put("erro", "Ação inválida.");
                resp.getWriter().write(gson.toJson(erro));
            }
        }
        catch (Exception e) {
            resp.setStatus(400);
            Map<String, String> erro = new HashMap<>();
            erro.put("erro", e.getMessage());
            resp.getWriter().write(gson.toJson(erro));
        }
    }
}