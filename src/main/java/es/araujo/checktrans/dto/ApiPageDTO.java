package es.araujo.checktrans.dto;

import es.araujo.checktrans.exception.InvalidParameterException;
import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public record ApiPageDTO<T>(int page, int size, long totalElements, int totalPages, List<T> items) {

    public static final int MAX_SIZE = 100;

    public static Pageable request(int page, int size, Sort sort) {
        if (size < 1 || size > MAX_SIZE) {
            throw new InvalidParameterException("size");
        }
        if (page < 0 || page > Integer.MAX_VALUE / size) {
            throw new InvalidParameterException("page");
        }
        return PageRequest.of(page, size, sort);
    }

    public static <S, T> ApiPageDTO<T> from(Page<S> page, Function<S, T> view) {
        return new ApiPageDTO<>(page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages(),
                page.getContent().stream().map(view).toList());
    }
}
