package controller;

import com.google.gson.Gson;
import dto.PainelDTO;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import service.AtendimentoService;

// Mapeia a rota /api/painel usada pelo painel público em polling periódico
@WebServlet("/api/painel")
public class PainelServlet extends HttpServlet {

    private final AtendimentoService service = new AtendimentoService();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json; charset=UTF-8");

        try {
            // Busca senha chamada mais recente e histórico das últimas chamadas via service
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