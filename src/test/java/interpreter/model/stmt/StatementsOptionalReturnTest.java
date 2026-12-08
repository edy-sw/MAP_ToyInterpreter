package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.StringValue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class StatementsOptionalReturnTest {

    @TempDir
    Path tempDir;

    @Test
    void allA2ToA4StatementsReturnEmptyOptional() throws Exception {
        Path file = tempDir.resolve("input.in");
        Files.writeString(file, "42\n");
        var fileExp = new ValueExp(new StringValue(file.toString()));

        PrgState state = PrgState.of(new NopStmt());

        assertTrue(new NopStmt().execute(state).isEmpty());
        assertTrue(new VarDeclStmt("v", new IntType()).execute(state).isEmpty());
        assertTrue(new AssignStmt("v", new ValueExp(new IntValue(10))).execute(state).isEmpty());
        assertTrue(new CompStmt(new NopStmt(), new NopStmt()).execute(state).isEmpty());
        assertTrue(new IfStmt(new ValueExp(new BoolValue(true)), new NopStmt(), new NopStmt()).execute(state).isEmpty());
        assertTrue(new PrintStmt(new VarExp("v")).execute(state).isEmpty());
        assertTrue(new OpenRFileStmt(fileExp).execute(state).isEmpty());
        assertTrue(new ReadFileStmt(fileExp, "v").execute(state).isEmpty());
        assertTrue(new CloseRFileStmt(fileExp).execute(state).isEmpty());
        assertTrue(new VarDeclStmt("r", new RefType(new IntType())).execute(state).isEmpty());
        assertTrue(new NewStmt("r", new ValueExp(new IntValue(5))).execute(state).isEmpty());
        assertTrue(new WriteHeapStmt("r", new ValueExp(new IntValue(9))).execute(state).isEmpty());
        assertTrue(new WhileStmt(new ValueExp(new BoolValue(false)), new NopStmt()).execute(state).isEmpty());
    }
}
