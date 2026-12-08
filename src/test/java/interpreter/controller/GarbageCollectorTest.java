package interpreter.controller;

import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.IValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GarbageCollectorTest {
    // State of Ex9 after new(v, 30): v -> (3, int), a -> (2, Ref(int))
    private final List<IValue> symTable = List.of(
            new RefValue(3, new IntType()),
            new RefValue(2, new RefType(new IntType()))
    );

    private final Map<Integer, IValue> heap = Map.of(
            1, new IntValue(20),
            2, new RefValue(1, new IntType()),
            3, new IntValue(30),
            4, new IntValue(7)
    );

    @Test
    void keepsLocationsReachableThroughTheHeapAndRemovesGarbage() {
        Set<Integer> roots = GarbageCollector.getAddrFromSymTable(symTable);
        Map<Integer, IValue> kept = GarbageCollector.safeGarbageCollector(roots, heap);

        // 1 is reachable via 2 -> (1, int), 2 and 3 are in symTable, 4 is unreachable garbage
        assertEquals(Set.of(1, 2, 3), kept.keySet());
        assertFalse(kept.containsKey(4));
    }

    @Test
    void unsafeCollectorDropsIndirectlyReachableAddress() {
        Set<Integer> roots = GarbageCollector.getAddrFromSymTable(symTable);
        Map<Integer, IValue> kept = GarbageCollector.unsafeGarbageCollector(roots, heap);

        assertEquals(Set.of(2, 3), kept.keySet());
    }

    @Test
    void keepsLocationReachableOnlyFromChildThreadSymTable() {
        List<IValue> parentSymTable = List.of(new IntValue(10));
        List<IValue> childSymTable = List.of(new RefValue(1, new IntType()));
        Map<Integer, IValue> sharedHeap = Map.of(
                1, new IntValue(42),
                2, new IntValue(99)
        );

        List<IValue> allSymTableValues = List.of(parentSymTable, childSymTable).stream()
                .flatMap(List::stream)
                .toList();
        Set<Integer> roots = GarbageCollector.getAddrFromSymTable(allSymTableValues);
        Map<Integer, IValue> kept = GarbageCollector.safeGarbageCollector(roots, sharedHeap);

        assertEquals(Set.of(1), kept.keySet());
        assertEquals(new IntValue(42), kept.get(1));
    }
}