package io.github.piscescup.pcommon.lang.annotation;

import java.lang.annotation.Annotation;
import java.lang.reflect.AnnotatedElement;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Optional;

import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * Searches runtime annotations on classes, methods, fields and other annotated elements.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class AnnotationUtils {
    private AnnotationUtils() {}

    /**
     * Finds the first matching annotation, searching the element before its
     * meta-annotations, one level at a time. At each element the lookup follows
     * {@link AnnotatedElement#getAnnotationsByType(Class)} for repeatable and
     * inherited annotations. Each annotation type is visited at most once.
     *
     * @param element the element to inspect
     * @param type the requested annotation type
     * @param <A> the annotation type
     * @return the nearest match, or an empty result
     */
    public static <A extends Annotation> Optional<A> findAnnotation(AnnotatedElement element, Class<A> type) {
        requireNonNull(element, "element");
        requireNonNull(type, "type");
        var pending = new ArrayDeque<AnnotatedElement>();
        var visited = new HashSet<AnnotatedElement>();
        pending.add(element);
        visited.add(element);
        while (!pending.isEmpty()) {
            AnnotatedElement current = pending.removeFirst();
            A[] matches = current.getAnnotationsByType(type);
            if (matches.length > 0) return Optional.of(matches[0]);
            for (Annotation annotation : current.getAnnotations()) {
                var annotationType = annotation.annotationType();
                if (visited.add(annotationType)) pending.addLast(annotationType);
            }
        }
        return Optional.empty();
    }

    /**
     * Checks for an annotation using the same search as {@link #findAnnotation}.
     *
     * @param element the element to inspect
     * @param type the requested annotation type
     * @return whether the annotation was found
     */
    public static boolean hasAnnotation(AnnotatedElement element, Class<? extends Annotation> type) {
        return findAnnotation(element, type).isPresent();
    }
}
