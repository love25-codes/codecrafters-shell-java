import java.util.Scanner;
import java.io.File;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.print("$ ");
            String command = sc.nextLine();
            if (command.equals("exit")) {
                break;
            }
            if (command.startsWith("echo ")) {
                System.out.println(command.substring(5));
            } else if (command.equals("pwd")) {
                System.out.println(System.getProperty("user.dir"));
            }

            else if (command.startsWith("type ")) {
                String str = command.substring(5);
                if (str.equals("echo")) {
                    System.out.println("echo is a shell builtin");
                } 
                else if (str.equals("exit")) {
                    System.out.println("exit is a shell builtin");
                } 
                else if (str.equals("pwd")) {
                    System.out.println("pwd is a shell builtin");
                } 
                else if (str.equals("type")) {
                    System.out.println("type is a shell builtin");
                } 
                else {

                    String path = System.getenv("PATH");

                    boolean found = false;

                    for (String dir : path.split(":")) {

                        File file = new File(dir, str);

                        if (file.exists() && file.canExecute()) {
                            System.out.println(str + " is " + file.getPath());
                            found = true;
                            break;
                        }
                    }

                    if (!found) {
                        System.out.println(str + ": not found");
                    }
                }
            } else {

                String[] parts = command.split(" ");
                String program = parts[0];

                boolean found = false;

                String path = System.getenv("PATH");

                for (String dir : path.split(":")) {

                    File file = new File(dir, program);
                    if (file.exists() && file.canExecute()) {

                        ProcessBuilder pb = new ProcessBuilder(parts);
                        pb.inheritIO();

                        Process process = pb.start();

                        process.waitFor();

                        found = true;
                        break;
                    }
                }
                if (!found) {
                    System.out.println(program + ": command not found");
                }

            }

        }

    }
}
