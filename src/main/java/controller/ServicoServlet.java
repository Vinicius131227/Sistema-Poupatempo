package controller;

import com.google.gson.Gson;
import database.ServicoDao;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import model.Servico;

@WebServlet("/api/servicos")
public class ServicoServlet extends HttpServlet {

    private final ServicoDao servicoDao = new ServicoDao();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json; charset=UTF-8");

        try {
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