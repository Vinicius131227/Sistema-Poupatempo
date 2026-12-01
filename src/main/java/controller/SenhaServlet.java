package controller;

import com.google.gson.Gson;
import dto.SenhaDTO;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import service.AtendimentoService;
import database.SenhaDao;
import service.ReservaGuiche;

@WebServlet("/api/senhas")
public class SenhaServlet extends HttpServlet {

    private final AtendimentoService service = new AtendimentoService();
    private final SenhaDao senhaDao = new SenhaDao();
    private final Gson gson = new Gson();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json; charset=UTF-8");
        String acao = req.getParameter("acao");

        try {
            // As ações do atendente exigem uma reserva na sessão atual.
            if ("chamar".equals(acao) || "rechamar".equals(acao)
                    || "iniciar".equals(acao) || "finalizar".equals(acao)
                    || "ausente".equals(acao)) {

                int guicheReservado = Integer.parseInt(req.getParameter("guicheId"));

                if (!ReservaGuiche.pertenceASessao(req.getSession(false), guicheReservado)) {
                    resp.setStatus(403);
                    resp.getWriter().write("{\"erro\":\"Selecione o guichê novamente para continuar.\"}");
                    return;
                }

                // Só a senha ativa do guichê reservado pode receber essas ações.
                if (!"chamar".equals(acao)) {
                    int senhaId = Integer.parseInt(req.getParameter("senhaId"));
                    SenhaDTO senhaAtiva = senhaDao.buscarAtivaDoGuiche(guicheReservado);

                    if (senhaAtiva == null || senhaAtiva.getId() != senhaId) {
                        resp.setStatus(409);
                        resp.getWriter().write("{\"erro\":\"A senha deixou de estar ativa neste guichê.\"}");
                        return;
                    }
                }
            }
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
                }
                else {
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