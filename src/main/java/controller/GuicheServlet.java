package controller;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import database.GuicheDao;
import database.SenhaDao;
import dto.SenhaDTO;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import model.Guiche;
import service.AtendimentoService;
import service.ReservaGuiche;

@WebServlet("/api/guiches")
public class GuicheServlet extends HttpServlet {

    private final GuicheDao guicheDao = new GuicheDao();
    private final SenhaDao senhaDao = new SenhaDao();
    private final AtendimentoService atendimentoService = new AtendimentoService();
    private final Gson gson = new Gson();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json; charset=UTF-8");

        String acao = req.getParameter("acao");
        String abaId = req.getParameter("abaId");

        try {
            int guicheId = Integer.parseInt(req.getParameter("id"));

            if ("liberar".equals(acao)) {
                ReservaGuiche.liberar(abaId, guicheId);
                resp.getWriter().write("{\"liberado\":true}");
                return;
            }

            if (guicheDao.buscarPorId(guicheId) == null) {
                resp.setStatus(404);
                resp.getWriter().write("{\"erro\":\"Guichê não encontrado.\"}");
                return;
            }

            if (!ReservaGuiche.reservar(req.getSession(), abaId, guicheId)) {
                resp.setStatus(409);
                resp.getWriter().write("{\"erro\":\"Este guichê já está em uso em outra aba ou por outro atendente.\"}");
                return;
            }

            resp.getWriter().write("{\"reservado\":true}");
        } catch (NumberFormatException e) {
            resp.setStatus(400);
            resp.getWriter().write("{\"erro\":\"Selecione um guichê válido.\"}");
        } catch (java.sql.SQLException e) {
            resp.setStatus(500);
            resp.getWriter().write("{\"erro\":\"Não foi possível consultar o guichê.\"}");
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json; charset=UTF-8");

        try {
            String idParam = req.getParameter("id");
            String abaId = req.getParameter("abaId");

            if (idParam != null && !idParam.isEmpty()) {
                int guicheId = Integer.parseInt(idParam);

                if (abaId != null && !abaId.isEmpty()
                        && !ReservaGuiche.pertenceAAba(req.getSession(false), abaId, guicheId)) {
                    resp.setStatus(403);
                    resp.getWriter().write("{\"erro\":\"Este guichê não está mais reservado para esta aba.\"}");
                    return;
                }

                Guiche guiche = guicheDao.buscarPorId(guicheId);
                SenhaDTO senhaAtiva = senhaDao.buscarAtivaDoGuiche(guicheId);
                List<SenhaDTO> fila = atendimentoService.listarFilaOrdenadaDoGuiche(guicheId);

                Map<String, Object> dados = new HashMap<>();
                dados.put("guiche", guiche);
                dados.put("senhaAtiva", senhaAtiva);
                dados.put("fila", fila);

                resp.getWriter().write(gson.toJson(dados));
            }
            else {
                List<Guiche> guiches = guicheDao.listarTodos();
                JsonArray listaJson = new JsonArray();
                for (Guiche g : guiches) {
                    JsonObject obj = gson.toJsonTree(g).getAsJsonObject();
                    obj.addProperty("emUso", ReservaGuiche.estaReservadoPorOutro(g.getId(), abaId));
                    listaJson.add(obj);
                }
                resp.getWriter().write(gson.toJson(listaJson));
            }
        } catch (Exception e) {
            resp.setStatus(500);
            Map<String, String> erro = new HashMap<>();
            erro.put("erro", "Erro ao consultar guichês: " + e.getMessage());
            resp.getWriter().write(gson.toJson(erro));
        }
    }
}