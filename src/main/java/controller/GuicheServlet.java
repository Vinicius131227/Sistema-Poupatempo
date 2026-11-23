package controller;

import com.google.gson.Gson;
import database.GuicheDao;
import database.SenhaDao;
import dto.SenhaDTO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import model.Guiche;

@WebServlet("/api/guiches")
public class GuicheServlet extends HttpServlet {

    private final GuicheDao guicheDao = new GuicheDao();
    private final SenhaDao senhaDao = new SenhaDao();
    private final Gson gson = new Gson();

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