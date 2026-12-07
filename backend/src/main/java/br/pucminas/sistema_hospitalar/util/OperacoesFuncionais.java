package br.pucminas.sistema_hospitalar.util;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Operações reutilizáveis para filtrar, ordenar e agregar coleções do domínio. */
public final class OperacoesFuncionais {
    private OperacoesFuncionais() { }

    public static <T> List<T> filtrar(Collection<T> itens, Predicate<? super T> criterio) {
        return itens.stream().filter(criterio).toList();
    }

    public static <T> List<T> ordenar(Collection<T> itens, Comparator<? super T> criterio) {
        return itens.stream().sorted(criterio).toList();
    }

    public static <T> long contar(Collection<T> itens, Predicate<? super T> criterio) {
        return itens.stream().filter(criterio).count();
    }

    public static <T, K> Map<K, List<T>> agrupar(Collection<T> itens, Function<? super T, ? extends K> chave) {
        return itens.stream().collect(Collectors.groupingBy(chave));
    }
}
