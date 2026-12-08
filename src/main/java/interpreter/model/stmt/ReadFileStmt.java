package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.IExp;
import interpreter.model.type.IntType;
import interpreter.model.value.IntValue;
import interpreter.model.value.StringValue;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.Optional;

public record ReadFileStmt(IExp exp, String varName) implements IStmt {
    @Override
    public Optional<PrgState> execute(PrgState state) throws MyException {
        // S9: varName must be declared and of IntType
        var symTable = state.getSymTable();
        var heap = state.getHeap();

        if (!symTable.isDefined(varName)) {
            throw new StatementException("readFile: variable '" + varName + "' is not declared");
        }
        if (!symTable.lookup(varName).getType().equals(new IntType())) {
            throw new StatementException("readFile: variable '" + varName + "' is not of type int");
        }

        // Evaluate exp -> must be a StringValue
        if (!(exp.eval(symTable, heap) instanceof StringValue fileName)) {
            throw new StatementException("readFile: expression " + exp + " is not a string");
        }

        // File must be open in FileTable
        var fileTable = state.getFileTable();
        if (!fileTable.isDefined(fileName)) {
            throw new StatementException("readFile: file " + fileName + " is not open");
        }

        BufferedReader reader = fileTable.lookup(fileName);
        try {
            String line = reader.readLine();
            int val = (line == null) ? 0 : Integer.parseInt(line.strip());
            symTable.update(varName, new IntValue(val));
        } catch (IOException e) {
            throw new StatementException("readFile: error reading from " + fileName + ": " + e.getMessage());
        } catch (NumberFormatException e) {
            throw new StatementException("readFile: line from " + fileName + " is not a valid integer");
        }

        return Optional.empty();
    }

    @Override
    public String toString() {
        return "readFile(" + exp + ", " + varName + ")";
    }
}