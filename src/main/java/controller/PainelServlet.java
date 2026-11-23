package controller;

import com.google.gson.Gson;
import dto.PainelDTO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import service.AtendimentoService;

@WebServlet("/api/painel")
public class PainelServlet extends HttpServlet {

    private final AtendimentoService service = new AtendimentoService();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json; charset=UTF-8");

        try {
            PainelDTO painel = service.obterPainel();
            resp.getWriter().write(gson.toJson(painel));
        } catch (Exception e) {
            resp.setStatus(500);
            Map<String, String> erro = new HashMap<>();
            erro.put("erro", "Erro ao carregar painel: " + e.getMessage());
            resp.getWriter().write(gson.toJson(erro));
        }
    }
}