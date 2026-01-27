import tech.pacia.starlarkt.interpreter.Interpreter;
import tech.pacia.starlarkt.interpreter.StarInterpreterException;

void main(String[] args) {
    boolean verbose = true;

    if (args.length != 1) {
        System.err.println("must pass exactly 1 argument which is a path to a .star file");
        System.exit(1);
    }

    Path filePath = Path.of(args[0]);
    String fileContent;
    try {
        fileContent = Files.readString(filePath);
    } catch (IOException e) {
        throw new RuntimeException(e);
    }

    Interpreter interpreter = new Interpreter();
    try {
        // Red code is good, see KT-82245
        interpreter.execute(fileContent);
    } catch (StarInterpreterException e) {
        if (verbose) {
            e.printStackTrace();
        } else {
            System.err.println(e.getMessage());
        }
    }
}
