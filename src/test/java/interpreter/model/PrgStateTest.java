package interpreter.model;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.stmt.AssignStmt;
import interpreter.model.stmt.NopStmt;
import interpreter.model.stmt.VarDeclStmt;
import interpreter.model.type.IntType;
import interpreter.model.exp.ValueExp;
import interpreter.model.value.IntValue;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class PrgStateTest {

    @Test
    void idsAreDistinctAcrossSequentialAndConcurrentCreations() {
        Set<Integer> ids = ConcurrentHashMap.newKeySet();
        try (var executor = Executors.newFixedThreadPool(8)) {
            IntStream.range(0, 1_000).forEach(i ->
                    executor.submit(() -> ids.add(PrgState.of(new NopStmt()).getId())));
        }
        assertEquals(1_000, new HashSet<>(ids).size());
    }

    @Test
    void isNotCompletedReflectsExeStackState() throws MyException {
        PrgState state = PrgState.of(new NopStmt());
        assertTrue(state.isNotCompleted());

        assertTrue(state.oneStep().isEmpty());
        assertFalse(state.isNotCompleted());
    }

    @Test
    void oneStepOnEmptyStackThrowsStatementException() throws MyException {
        PrgState state = PrgState.of(new NopStmt());
        state.oneStep();
        assertFalse(state.isNotCompleted());
        assertThrows(StatementException.class, state::oneStep);
    }

    @Test
    void oneStepExecutesTopStatement() throws MyException {
        PrgState state = PrgState.of(new VarDeclStmt("v", new IntType()));
        state.oneStep();
        assertEquals(new IntValue(0), state.getSymTable().lookup("v"));

        state.getExeStack().push(new AssignStmt("v", new ValueExp(new IntValue(7))));
        state.oneStep();
        assertEquals(new IntValue(7), state.getSymTable().lookup("v"));
    }

    @Test
    void toLogStringAndToStringPrintIdFirst() {
        PrgState state = PrgState.of(new NopStmt());
        String expectedHeader = "Id: " + state.getId() + "\n";
        assertTrue(state.toLogString().startsWith(expectedHeader));
        assertTrue(state.toString().contains(expectedHeader + "ExeStack:"));
    }
}
