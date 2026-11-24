package controller;

import com.google.gson.Gson;
import database.ServicoDao;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import model.Servico;

// Mapeia a rota /api/servicos para listar os serviços disponíveis ao totem
@WebServlet("/api/servicos")
public class ServicoServlet extends HttpServlet {

    private final ServicoDao servicoDao = new ServicoDao();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json; charset=UTF-8");

        try {
            // Consulta todos os serviços no PostgreSQL via DAO e retorna em JSON
            List<Servico> servicos = servicoDao.listarTodos();
            resp.getWriter().write(gson.toJson(servicos));
        } catch (Exception e) {
            resp.setStatus(500);
            Map<String, String> erro = new HashMap<>();
            erro.put("erro", "Erro ao listar serviços: " + e.getMessage());
            resp.getWriter().write(gson.toJson(erro));
        }
    }
}