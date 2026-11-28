package org.example.controller;

import org.example.model.Produto;
import org.example.repository.ProdutoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@Controller
public class LojaController {

    @Autowired
    private ProdutoRepository produtoRepository;

    @GetMapping("/produto/{id}")
    public String detalhesProduto(@PathVariable("id") Integer id, Model model) {
        Produto produto = produtoRepository.findById(id).orElse(null);

        if (produto == null) {
            return "redirect:/";
        }

        // Busca até 4 mantos similares da mesma categoria (excluindo o produto atual)
        List<Produto> similares = produtoRepository.findAllComRelacionamentos().stream()
                .filter(p -> !p.getId().equals(produto.getId()))
                .filter(p -> produto.getCategoria() != null && p.getCategoria() != null
                        && produto.getCategoria().getId().equals(p.getCategoria().getId()))
                .limit(4)
                .toList();

        model.addAttribute("produto", produto);
        model.addAttribute("similares", similares);

        return "produto-detalhe";
    }
}