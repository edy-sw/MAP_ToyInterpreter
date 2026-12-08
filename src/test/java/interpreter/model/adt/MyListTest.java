package interpreter.model.adt;

import interpreter.exceptions.ADTException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class MyListTest {
    private IList<String> list;

    @BeforeEach
    void setUp() {
        list = new MyList<>();
    }

    @Test
    void addAndGet() throws ADTException {
        list.add("val1");
        list.add("val2");
        assertEquals(2, list.size());
        assertEquals("val1", list.get(0));
        assertEquals("val2", list.get(1));
    }

    @Test
    void indexOutOfBoundsThrows() {
        assertThrows(ADTException.class, () -> list.get(0));
    }

    @Test
    void concurrentAddsDoNotLoseItems() {
        IList<Integer> shared = new MyList<>();
        try (var executor = Executors.newFixedThreadPool(8)) {
            IntStream.range(0, 10_000).forEach(i ->
                    executor.submit(() -> shared.add(i)));
        }
        assertEquals(10_000, shared.size());
    }
}