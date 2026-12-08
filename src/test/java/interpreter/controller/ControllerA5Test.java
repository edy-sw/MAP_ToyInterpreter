package interpreter.controller;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.exp.ReadHeapExp;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.stmt.AssignStmt;
import interpreter.model.stmt.CompStmt;
import interpreter.model.stmt.ForkStmt;
import interpreter.model.stmt.IStmt;
import interpreter.model.stmt.NewStmt;
import interpreter.model.stmt.NopStmt;
import interpreter.model.stmt.PrintStmt;
import interpreter.model.stmt.VarDeclStmt;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import interpreter.repository.Repository;
import interpreter.view.Examples;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ControllerA5Test {

    @TempDir
    Path tempDir;

    @Test
    void removeCompletedPrgKeepsOnlyRunningStates() throws MyException {
        PrgState running = PrgState.of(new NopStmt());
        PrgState completed = PrgState.of(new NopStmt());
        completed.oneStep();

        Controller controller = new Controller(
                new Repository(running, tempDir.resolve("remove.txt").toString()), false);

        List<PrgState> result = controller.removeCompletedPrg(List.of(running, completed));
        assertEquals(List.of(running), result);
    }

    @Test
    void ex11ProducesExpectedSymTablesHeapAndOut() throws Exception {
        PrgState mainState = PrgState.of(Examples.EX11);
        Path logPath = tempDir.resolve("log11.txt");
        Repository repo = new Repository(mainState, logPath.toString());
        Controller controller = new Controller(repo, false);

        controller.allStep();

        // Main thread final SymTable: {v -> 10, a -> (1, int)}
        assertEquals(new IntValue(10), mainState.getSymTable().lookup("v"));
        assertEquals(new RefValue(1, new IntType()), mainState.getSymTable().lookup("a"));

        // Child thread from the final round: SymTable {v -> 32, a -> (1, int)}
        List<PrgState> lastRoundStates = repo.getPrgList();
        assertEquals(1, lastRoundStates.size());
        PrgState childState = lastRoundStates.getFirst();
        assertNotEquals(mainState.getId(), childState.getId());
        assertEquals(new IntValue(32), childState.getSymTable().lookup("v"));
        assertEquals(new RefValue(1, new IntType()), childState.getSymTable().lookup("a"));

        // Shared Heap: {1 -> 30}
        assertEquals(1, mainState.getHeap().getContent().size());
        assertEquals(new IntValue(30), mainState.getHeap().get(1));

        // Shared Out: {10, 30, 32, 30}
        assertEquals(
                List.of(new IntValue(10), new IntValue(30), new IntValue(32), new IntValue(30)),
                mainState.getOut().toList()
        );

        // Log file records both thread ids
        String log = Files.readString(logPath);
        assertTrue(log.contains("Id: " + mainState.getId()));
        assertTrue(log.contains("Id: " + childState.getId()));
    }

    @Test
    void garbageCollectorKeepsLocationReachableOnlyFromChildSymTable() throws Exception {
        // Ref int a; new(a, 10); fork(Ref int b; new(b, 20); print(rH(b))); new(a, 30); print(rH(a))
        // After parent executes new(a, 30), address 1 (old a) is dead, while child holds address 2 (b)
        // Wait: to guarantee child holds b across a GC round, allocate b in parent before fork,
        // then overwrite b in parent so only child still references address 2!
        IStmt program = new CompStmt(
                new VarDeclStmt("b", new RefType(new IntType())),
                new CompStmt(
                        new NewStmt("b", new ValueExp(new IntValue(42))), // addr 1
                        new CompStmt(
                                new ForkStmt(
                                        new CompStmt(
                                                new NopStmt(),
                                                new PrintStmt(new ReadHeapExp(new VarExp("b")))
                                        )
                                ),
                                new AssignStmt("b", new ValueExp(new RefValue(0, new IntType())))
                        )
                )
        );

        PrgState mainState = PrgState.of(program);
        Repository repo = new Repository(mainState, tempDir.resolve("gc-fork.txt").toString());
        Controller controller = new Controller(repo, false);

        controller.allStep();

        // Child printed 42 from address 1 even after parent dropped its reference to address 1
        assertEquals(List.of(new IntValue(42)), mainState.getOut().toList());
    }
}
