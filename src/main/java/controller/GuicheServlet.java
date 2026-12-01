package controller;

import com.google.gson.Gson;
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
import service.ReservaGuiche;

@WebServlet("/api/guiches")
public class GuicheServlet extends HttpServlet {

    private final GuicheDao guicheDao = new GuicheDao();
    private final SenhaDao senhaDao = new SenhaDao();
    private final Gson gson = new Gson();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        resp.setContentType("application/json; charset=UTF-8");

        try {
            int guicheId = Integer.parseInt(req.getParameter("id"));

            if (guicheDao.buscarPorId(guicheId) == null) {
                resp.setStatus(404);
                resp.getWriter().write("{\"erro\":\"Guichê não encontrado.\"}");
                return;
            }

            // A sessão identifica quem está usando o guichê.
            if (!ReservaGuiche.reservar(req.getSession(), guicheId)) {
                resp.setStatus(409);
                resp.getWriter().write("{\"erro\":\"Este guichê já está em uso por outro atendente.\"}");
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
        resp.setContentType("application/json; charset=UTF-8");

        try {
            String idParam = req.getParameter("id");

            if (idParam != null && !idParam.isEmpty()) {
                int guicheId = Integer.parseInt(idParam);
                Guiche guiche = guicheDao.buscarPorId(guicheId);
                SenhaDTO senhaAtiva = senhaDao.buscarAtivaDoGuiche(guicheId);
                List<SenhaDTO> fila = senhaDao.listarAguardandoPorGuiche(guicheId);

                Map<String, Object> dados = new HashMap<>();
                dados.put("guiche", guiche);
                dados.put("senhaAtiva", senhaAtiva);
                dados.put("fila", fila);

                resp.getWriter().write(gson.toJson(dados));
            } else {
                List<Guiche> guiches = guicheDao.listarTodos();
                resp.getWriter().write(gson.toJson(guiches));
            }
        } catch (Exception e) {
            resp.setStatus(500);
            Map<String, String> erro = new HashMap<>();
            erro.put("erro", "Erro ao consultar guichês: " + e.getMessage());
            resp.getWriter().write(gson.toJson(erro));
        }
    }
}