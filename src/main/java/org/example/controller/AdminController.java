package org.example.controller;

import org.example.model.Categoria;
import org.example.model.Produto;
import org.example.model.Promocao;
import org.example.model.Selo;
import org.example.model.Time;
import org.example.repository.CategoriaRepository;
import org.example.repository.LigaRepository;
import org.example.repository.ProdutoRepository;
import org.example.repository.PromocaoRepository;
import org.example.repository.SeloRepository;
import org.example.repository.TimeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Base64;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private TimeRepository timeRepository;

    @Autowired
    private SeloRepository seloRepository;

    @Autowired
    private LigaRepository ligaRepository;

    @Autowired
    private PromocaoRepository promocaoRepository;

    @GetMapping("/login")
    public String login() {
        return "admin/login";
    }

    @GetMapping
    public String dashboard(Model model) {

        Produto produtoForm = new Produto();
        produtoForm.setCategoria(new Categoria());
        produtoForm.setTime(new Time());
        produtoForm.setSelo(new Selo());

        model.addAttribute("produtos", produtoRepository.findAllComRelacionamentos());
        model.addAttribute("categorias", categoriaRepository.findAll());
        model.addAttribute("times", timeRepository.findAll());
        model.addAttribute("ligas", ligaRepository.findAll());
        model.addAttribute("selos", seloRepository.findAll());
        model.addAttribute("promocoes", promocaoRepository.findAll());

        model.addAttribute("novoProduto", produtoForm);
        model.addAttribute("novaCategoria", new Categoria());
        model.addAttribute("categoria", new Categoria());
        model.addAttribute("novoTime", new Time());
        model.addAttribute("time", new Time());
        model.addAttribute("novaPromocao", new Promocao());
        model.addAttribute("temporada", "");
        return "admin/dashboard";
    }

    @PostMapping("/produtos/salvar")
    public String salvarProduto(@ModelAttribute Produto produto,
                                @RequestParam(value = "ligaPersonalizada", required = false) String ligaPersonalizada,
                                @RequestParam(value = "timePersonalizado", required = false) String timePersonalizado,
                                @RequestParam(value = "fileImagem", required = false) MultipartFile fileImagem) {

        // Evita TransientPropertyValueException quando campos opcionais vêm vazios ("Sem Selo", etc.)
        if (produto.getCategoria() != null && produto.getCategoria().getId() == null) {
            produto.setCategoria(null);
        }
        if (produto.getTime() != null && produto.getTime().getId() == null) {
            produto.setTime(null);
        }
        if (produto.getSelo() != null && produto.getSelo().getId() == null) {
            produto.setSelo(null);
        }

        // Preserva a imagem já salva no banco caso esteja editando e não envie nova foto
        if (produto.getId() != null && (fileImagem == null || fileImagem.isEmpty())) {
            produtoRepository.findById(produto.getId()).ifPresent(prodExistente -> {
                produto.setImagemUrl(prodExistente.getImagemUrl());
            });
        }

        if (timePersonalizado != null && !timePersonalizado.isBlank()) {
            Time timeNovo = new Time();
            timeNovo.setNome(timePersonalizado);
            timeNovo.setIsRetro(false);

            if (!ligaRepository.findAll().isEmpty()) {
                timeNovo.setLiga(ligaRepository.findAll().get(0));
            }

            timeRepository.save(timeNovo);
            produto.setTime(timeNovo);
        }

        if (produto.getQualidade() == null || produto.getQualidade().isBlank()) {
            produto.setQualidade("Qualidade Thai 1.1");
        }

        if (produto.getAtivo() == null) {
            produto.setAtivo(true);
        }

        // Converte a imagem para Base64 e salva direto no banco de dados
        if (fileImagem != null && !fileImagem.isEmpty()) {
            try {
                String contentType = fileImagem.getContentType();
                if (contentType == null) {
                    contentType = "image/jpeg";
                }
                String base64 = Base64.getEncoder().encodeToString(fileImagem.getBytes());
                produto.setImagemUrl("data:" + contentType + ";base64," + base64);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        produtoRepository.save(produto);
        return "redirect:/admin";
    }

    @GetMapping("/produtos/excluir/{id}")
    public String excluirProduto(@PathVariable("id") Integer id) {
        produtoRepository.deleteById(id);
        return "redirect:/admin";
    }

    @PostMapping("/categorias/salvar")
    public String salvarCategoria(@ModelAttribute Categoria categoria) {
        categoriaRepository.save(categoria);
        return "redirect:/admin";
    }

    @PostMapping("/times/salvar")
    public String salvarTime(@ModelAttribute Time time) {
        timeRepository.save(time);
        return "redirect:/admin";
    }

    @GetMapping("/produtos/editar/{id}")
    public String editarProduto(@PathVariable("id") Integer id, Model model) {
        Produto produto = produtoRepository.findById(id).orElse(null);

        if (produto == null) {
            return "redirect:/admin";
        }

        if (produto.getCategoria() == null) produto.setCategoria(new Categoria());
        if (produto.getTime() == null) produto.setTime(new Time());
        if (produto.getSelo() == null) produto.setSelo(new Selo());

        // Mantém o formulário lateral limpo para novos cadastros
        Produto produtoFormVazio = new Produto();
        produtoFormVazio.setCategoria(new Categoria());
        produtoFormVazio.setTime(new Time());
        produtoFormVazio.setSelo(new Selo());

        model.addAttribute("produtos", produtoRepository.findAllComRelacionamentos());
        model.addAttribute("categorias", categoriaRepository.findAll());
        model.addAttribute("times", timeRepository.findAll());
        model.addAttribute("ligas", ligaRepository.findAll());
        model.addAttribute("selos", seloRepository.findAll());
        model.addAttribute("promocoes", promocaoRepository.findAll());

        model.addAttribute("novoProduto", produtoFormVazio);
        model.addAttribute("produtoEditando", produto); // Abre o modal flutuante
        model.addAttribute("novaCategoria", new Categoria());
        model.addAttribute("categoria", new Categoria());
        model.addAttribute("novoTime", new Time());
        model.addAttribute("time", new Time());
        model.addAttribute("novaPromocao", new Promocao());
        model.addAttribute("temporada", produto.getTemporada());

        return "admin/dashboard";
    }
    // --- GESTÃO DE PROMOÇÕES E BANNERS ---

    @PostMapping("/promocoes/salvar")
    public String salvarPromocao(@ModelAttribute Promocao promocao,
                                 @RequestParam(value = "fileBanner", required = false) MultipartFile fileBanner,
                                 @RequestParam(value = "produtosIds", required = false) List<Integer> produtosIds) {

        if (promocao.getId() != null && (fileBanner == null || fileBanner.isEmpty())) {
            promocaoRepository.findById(promocao.getId()).ifPresent(pExistente -> {
                promocao.setImagemUrl(pExistente.getImagemUrl());
            });
        }

        if (produtosIds != null && !produtosIds.isEmpty()) {
            List<Produto> produtosSelecionados = produtoRepository.findAllById(produtosIds);
            promocao.setProdutos(produtosSelecionados);
        } else {
            promocao.getProdutos().clear();
        }

        // Converte o banner para Base64 e salva direto no banco de dados
        if (fileBanner != null && !fileBanner.isEmpty()) {
            try {
                String contentType = fileBanner.getContentType();
                if (contentType == null) {
                    contentType = "image/jpeg";
                }
                String base64 = Base64.getEncoder().encodeToString(fileBanner.getBytes());
                promocao.setImagemUrl("data:" + contentType + ";base64," + base64);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        if (promocao.getAtiva() == null) {
            promocao.setAtiva(true);
        }

        promocaoRepository.save(promocao);
        return "redirect:/admin";
    }

    @GetMapping("/promocoes/editar/{id}")
    public String editarPromocao(@PathVariable("id") Integer id, Model model) {
        Promocao promocao = promocaoRepository.findById(id).orElse(null);
        if (promocao == null) {
            return "redirect:/admin";
        }

        Produto produtoForm = new Produto();
        produtoForm.setCategoria(new Categoria());
        produtoForm.setTime(new Time());
        produtoForm.setSelo(new Selo());

        model.addAttribute("produtos", produtoRepository.findAllComRelacionamentos());
        model.addAttribute("categorias", categoriaRepository.findAll());
        model.addAttribute("times", timeRepository.findAll());
        model.addAttribute("ligas", ligaRepository.findAll());
        model.addAttribute("selos", seloRepository.findAll());
        model.addAttribute("promocoes", promocaoRepository.findAll());

        model.addAttribute("novoProduto", produtoForm);
        model.addAttribute("novaCategoria", new Categoria());
        model.addAttribute("categoria", new Categoria());
        model.addAttribute("novoTime", new Time());
        model.addAttribute("time", new Time());
        model.addAttribute("novaPromocao", promocao);
        model.addAttribute("temporada", "");

        return "admin/dashboard";
    }

    @GetMapping("/promocoes/status/{id}")
    public String alternarStatusPromocao(@PathVariable("id") Integer id) {
        promocaoRepository.findById(id).ifPresent(p -> {
            p.setAtiva(!Boolean.TRUE.equals(p.getAtiva()));
            promocaoRepository.save(p);
        });
        return "redirect:/admin";
    }

    @GetMapping("/promocoes/excluir/{id}")
    public String excluirPromocao(@PathVariable("id") Integer id) {
        promocaoRepository.deleteById(id);
        return "redirect:/admin";
    }
    @PostMapping("/produtos/{id}/ordem")
    public String atualizarOrdem(@PathVariable("id") Integer id,
                                 @RequestParam("acao") String acao,
                                 @RequestParam(value = "valor", required = false) Integer valor) {
        produtoRepository.findById(id).ifPresent(produto -> {
            int atual = produto.getOrdemExibicao();
            switch (acao) {
                case "topo" -> produto.setOrdemExibicao(1);
                case "subir" -> produto.setOrdemExibicao(Math.max(1, atual - 1));
                case "descer" -> produto.setOrdemExibicao(atual + 1);
                case "definir" -> produto.setOrdemExibicao(valor != null && valor > 0 ? valor : 999);
            }
            produtoRepository.save(produto);
        });
        return "redirect:/admin";
    }
}