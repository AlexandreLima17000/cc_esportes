package org.example.repository;

import org.example.model.Produto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProdutoRepository extends JpaRepository<Produto, Integer> {

    @Query("SELECT p FROM Produto p " +
            "LEFT JOIN FETCH p.categoria " +
            "LEFT JOIN FETCH p.time " +
            "LEFT JOIN FETCH p.selo " +
            "ORDER BY COALESCE(p.ordemExibicao, 999) ASC, p.id DESC")
    List<Produto> findAllComRelacionamentos();

    @Query("SELECT p FROM Produto p " +
            "WHERE LOWER(p.nome) LIKE LOWER(CONCAT('%', :nome, '%')) " +
            "ORDER BY COALESCE(p.ordemExibicao, 999) ASC, p.id DESC")
    List<Produto> findByNomeContainingIgnoreCase(@Param("nome") String nome);

    @Query("SELECT p FROM Produto p " +
            "WHERE p.categoria.id = :categoriaId " +
            "ORDER BY COALESCE(p.ordemExibicao, 999) ASC, p.id DESC")
    List<Produto> findByCategoriaId(@Param("categoriaId") Integer categoriaId);
}