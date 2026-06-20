import java.util.ArrayList;
import java.util.Scanner;
import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintStream;

public class Main {

    static class Job {
        int jobNumber;
        long pid;
        String command;
        String status;
        Process process;

        Job(int jobNumber, long pid, String command, String status, Process process) {
            this.jobNumber = jobNumber;
            this.pid = pid;
            this.command = command;
            this.status = status;
            this.process = process;
        }
    }

    public static void reapJobs(ArrayList<Job> jobs) {

        ArrayList<Job> completedJobs = new ArrayList<>();

        // Update statuses
        for (Job job : jobs) {
            if (!job.process.isAlive()) {
                job.status = "Done";
            }
        }

        // Print Done jobs only
        for (int i = 0; i < jobs.size(); i++) {

            Job job = jobs.get(i);

            if (!job.status.equals("Done")) {
                continue;
            }

            char marker = ' ';

            if (i == jobs.size() - 1) {
                marker = '+';
            } else if (i == jobs.size() - 2) {
                marker = '-';
            }

            String displayCommand = job.command;

            if (displayCommand.endsWith(" &")) {
                displayCommand = displayCommand.substring(
                        0,
                        displayCommand.length() - 2);
            }

            System.out.printf(
                    "[%d]%c  %-24s%s%n",
                    job.jobNumber,
                    marker,
                    "Done",
                    displayCommand);

            completedJobs.add(job);
        }

        jobs.removeAll(completedJobs);
    }

    public static String[] parseCommand(String command) {

        ArrayList<String> arguments = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        boolean insideSingleQuote = false;
        boolean insideDoubleQuote = false;

        for (int i = 0; i < command.length(); i++) {

            char ch = command.charAt(i);

            // handling backslash
            if (ch == '\\' && insideDoubleQuote) {

                if (i + 1 < command.length()) {
                    char next = command.charAt(i + 1);

                    // Only these are escaped
                    if (next == '"' || next == '\\') {

                        current.append(next);
                        i++;
                    } else {

                        // keep backslash literally
                        current.append('\\');
                    }
                }
                continue;
            }

            // Outside quotes
            if (ch == '\\' && !insideSingleQuote && !insideDoubleQuote) {

                if (i + 1 < command.length()) {

                    current.append(command.charAt(i + 1));
                    i++;
                }
                continue;
            }

            // handle single quotes
            if (ch == '\'' && !insideDoubleQuote) {
                insideSingleQuote = !insideSingleQuote;
            }

            // handle double quotes
            else if (ch == '"' && !insideSingleQuote) {
                insideDoubleQuote = !insideDoubleQuote;
            }

            // space separates arguments only outside quotes
            else if (ch == ' ' && !insideSingleQuote && !insideDoubleQuote) {

                if (current.length() > 0) {
                    arguments.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(ch);
            }
        }

        // outside for loop
        if (current.length() > 0) {
            arguments.add(current.toString());
        }

        return arguments.toArray(new String[0]);

    }

    public static int getNextJobNumber(ArrayList<Job> jobs) {

        if (jobs.isEmpty()) {
            return 1;
        }

        int highest = 0;

        for (Job job : jobs) {
            highest = Math.max(highest, job.jobNumber);
        }

        return highest + 1;
    }

    public static boolean isBuiltin(String cmd) {

        return cmd.equals("echo")
                || cmd.equals("type")
                || cmd.equals("pwd")
                || cmd.equals("cd")
                || cmd.equals("jobs")
                || cmd.equals("exit");
    }

    public static String executeBuiltin(
            String[] args,
            String currentDirectory) {

        StringBuilder output = new StringBuilder();

        String cmd = args[0];

        if (cmd.equals("echo")) {

            for (int i = 1; i < args.length; i++) {

                if (i > 1) {
                    output.append(" ");
                }

                output.append(args[i]);
            }

            output.append("\n");
        }

        else if (cmd.equals("pwd")) {

            output.append(currentDirectory).append("\n");
        }

        else if (cmd.equals("type")) {

            String target = args[1];

            if (isBuiltin(target)) {

                output.append(target)
                        .append(" is a shell builtin\n");

            } else {

                String path = System.getenv("PATH");

                boolean found = false;

                for (String dir : path.split(":")) {

                    File file = new File(dir, target);

                    if (file.exists() && file.canExecute()) {

                        output.append(target)
                                .append(" is ")
                                .append(file.getPath())
                                .append("\n");

                        found = true;
                        break;
                    }
                }

                if (!found) {

                    output.append(target)
                            .append(": not found\n");
                }
            }
        }

        return output.toString();
    }

    public static ArrayList<String> splitPipeline(String command) {

        ArrayList<String> parts = new ArrayList<>();

        StringBuilder current = new StringBuilder();

        boolean insideSingleQuote = false;
        boolean insideDoubleQuote = false;

        for (int i = 0; i < command.length(); i++) {

            char ch = command.charAt(i);

            if (ch == '\'' && !insideDoubleQuote) {

                insideSingleQuote = !insideSingleQuote;
            }

            else if (ch == '"' && !insideSingleQuote) {

                insideDoubleQuote = !insideDoubleQuote;
            }

            if (ch == '|' && !insideSingleQuote && !insideDoubleQuote) {

                parts.add(current.toString());
                current.setLength(0);
                continue;
            }

            current.append(ch);
        }

        parts.add(current.toString());

        return parts;
    }

    public static void main(String[] args) throws Exception {

        String currentDirectory = System.getProperty("user.dir");
        Scanner sc = new Scanner(System.in);
        ArrayList<Job> jobs = new ArrayList<>();

        while (true) {

            reapJobs(jobs);
            System.out.print("$ ");
            String command = sc.nextLine();
            if (command.equals("exit")) {
                break;
            }
            if (command.contains("|")) {

                ArrayList<String> pipelineParts = splitPipeline(command);

                ArrayList<Process> processes = new ArrayList<>();
                Process previousProcess = null;

                for (int i = 0; i < pipelineParts.size(); i++) {

                    String stage = pipelineParts.get(i).trim();

                    String[] stageArgs = parseCommand(stage);

                    boolean builtin = isBuiltin(stageArgs[0]);

                    // BUILTIN COMMAND
                    if (builtin) {

                        String output = executeBuiltin(
                                stageArgs,
                                currentDirectory);

                        // Last stage builtin -> print directly
                        if (i == pipelineParts.size() - 1) {

                            System.out.print(output);

                            if (previousProcess != null) {

                                try {
                                    previousProcess.destroy();
                                } catch (Exception e) {
                                }
                            }

                            previousProcess = null;
                            break;
                        }

                        // Create fake process using cat
                        Process fakeProcess = new ProcessBuilder("cat").start();

                        fakeProcess.getOutputStream()
                                .write(output.getBytes());

                        fakeProcess.getOutputStream().close();

                        processes.add(fakeProcess);

                        previousProcess = fakeProcess;

                        continue;
                    }

                    ProcessBuilder pb = new ProcessBuilder(stageArgs);

                    pb.redirectError(
                            ProcessBuilder.Redirect.INHERIT);

                    if (i == pipelineParts.size() - 1) {

                        pb.redirectOutput(
                                ProcessBuilder.Redirect.INHERIT);
                    }

                    Process currentProcess = pb.start();

                    processes.add(currentProcess);

                    if (previousProcess != null) {

                        Process source = previousProcess;
                        Process destination = currentProcess;

                        Thread pipeThread = new Thread(() -> {

                            try {

                                byte[] buffer = new byte[8192];
                                int n;

                                while ((n = source.getInputStream()
                                        .read(buffer)) != -1) {

                                    destination.getOutputStream()
                                            .write(buffer, 0, n);

                                    destination.getOutputStream()
                                            .flush();
                                }

                                destination.getOutputStream()
                                        .close();

                            } catch (Exception e) {
                            }
                        });

                        pipeThread.start();
                    }

                    previousProcess = currentProcess;
                }

                for (Process p : processes) {

                    try {
                        p.waitFor();
                    } catch (Exception e) {
                    }
                }

                continue;
            }

            if (command.startsWith("echo ")) {

                String[] parts = parseCommand(command);
                ArrayList<String> cleanArgs = new ArrayList<>();

                String redirectFile = null;
                String stderrFile = null;
                boolean appendMode = false;

                for (int i = 0; i < parts.length; i++) {

                    if (parts[i].equals(">") || parts[i].equals("1>")) {

                        redirectFile = parts[i + 1];
                        i++;

                    } else if (parts[i].equals(">>") || parts[i].equals("1>>")) {

                        redirectFile = parts[i + 1];
                        appendMode = true;
                        i++;

                    } else if (parts[i].equals("2>")) {

                        stderrFile = parts[i + 1];
                        i++;

                    } else if (parts[i].equals("2>>")) {

                        stderrFile = parts[i + 1];
                        i++;
                    } else {
                        cleanArgs.add(parts[i]);
                    }
                }

                PrintStream output = System.out;
                if (stderrFile != null) {

                    if (command.contains("2>>")) {
                        new FileOutputStream(stderrFile, true).close();
                    } else {
                        new FileOutputStream(stderrFile).close();
                    }
                }

                if (redirectFile != null) {
                    output = new PrintStream(new FileOutputStream(redirectFile, appendMode));
                }

                for (int i = 1; i < cleanArgs.size(); i++) {

                    if (i > 1) {
                        output.print(" ");
                    }
                    output.print(cleanArgs.get(i));
                }

                output.println();

                if (redirectFile != null) {
                    output.close();
                }

            } else if (command.equals("pwd")) {
                System.out.println(currentDirectory);
            } else if (command.equals("jobs")) {

                ArrayList<Job> completedJobs = new ArrayList<>();

                for (Job job : jobs) {
                    if (!job.process.isAlive()) {
                        job.status = "Done";
                    }
                }

                for (int i = 0; i < jobs.size(); i++) {

                    Job job = jobs.get(i);

                    char marker = ' ';

                    if (i == jobs.size() - 1) {
                        marker = '+';
                    } else if (i == jobs.size() - 2) {
                        marker = '-';
                    }

                    String displayCommand = job.command;

                    if (job.status.equals("Done")) {

                        if (displayCommand.endsWith(" &")) {
                            displayCommand = displayCommand.substring(
                                    0,
                                    displayCommand.length() - 2);
                        }

                        completedJobs.add(job);
                    }

                    System.out.printf(
                            "[%d]%c  %-24s%s%n",
                            job.jobNumber,
                            marker,
                            job.status,
                            displayCommand);
                }

                jobs.removeAll(completedJobs);
            } else if (command.startsWith("cd ")) {

                String path = command.substring(3);
                File directory;

                if (path.equals("~")) {
                    path = System.getenv("HOME");
                }

                if (path.startsWith("/")) {
                    directory = new File(path);
                } else {
                    directory = new File(currentDirectory, path);
                }

                if (directory.exists() && directory.isDirectory()) {
                    currentDirectory = directory.getCanonicalPath();
                } else {
                    System.out.println(
                            "cd: " + path + ": No such file or directory");
                }
            } else if (command.startsWith("type ")) {
                String str = command.substring(5);
                if (str.equals("echo")) {
                    System.out.println("echo is a shell builtin");
                } else if (str.equals("exit")) {
                    System.out.println("exit is a shell builtin");
                } else if (str.equals("pwd")) {
                    System.out.println("pwd is a shell builtin");
                } else if (str.equals("cd")) {
                    System.out.println("cd is a shell builtin");
                } else if (str.equals("type")) {
                    System.out.println("type is a shell builtin");
                } else if (str.equals("jobs")) {
                    System.out.println("jobs is a shell builtin");
                } else {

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

                String[] parts = parseCommand(command);

                if (parts.length == 0) {
                    continue;
                }

                // HANDLE OUTPUT REDIRECTION
                String stdoutFile = null;
                String stderrFile = null;
                boolean appendStdout = false;
                boolean appendStderr = false;

                ArrayList<String> cleanArgs = new ArrayList<>();

                for (int i = 0; i < parts.length; i++) {
                    if (parts[i].equals(">") || parts[i].equals("1>")) {

                        stdoutFile = parts[i + 1];
                        i++;

                    } else if (parts[i].equals(">>") || parts[i].equals("1>>")) {

                        stdoutFile = parts[i + 1];
                        appendStdout = true;
                        i++;

                    } else if (parts[i].equals("2>")) {

                        stderrFile = parts[i + 1];
                        appendStderr = false;
                        i++;

                    } else if (parts[i].equals("2>>")) {

                        stderrFile = parts[i + 1];
                        appendStderr = true;
                        i++;

                    } else {
                        cleanArgs.add(parts[i]);
                    }
                }

                parts = cleanArgs.toArray(new String[0]);

                boolean background = false;

                if (parts.length > 0 && parts[parts.length - 1].equals("&")) {

                    background = true;

                    ArrayList<String> temp = new ArrayList<>();

                    for (int i = 0; i < parts.length - 1; i++) {
                        temp.add(parts[i]);
                    }

                    parts = temp.toArray(new String[0]);
                }

                String program = parts[0];
                boolean found = false;

                String path = System.getenv("PATH");

                for (String dir : path.split(":")) {

                    File executable = new File(dir, program);

                    if (executable.exists() && executable.canExecute()) {

                        ProcessBuilder pb = new ProcessBuilder(parts);
                        pb.redirectInput(ProcessBuilder.Redirect.INHERIT);

                        // if redirect exists
                        if (stdoutFile != null) {
                            if (appendStdout) {

                                pb.redirectOutput(ProcessBuilder.Redirect.appendTo(new File(stdoutFile)));

                            } else {
                                pb.redirectOutput(ProcessBuilder.Redirect.to(new File(stdoutFile)));
                            }

                        } else {

                            pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                        }
                        if (stderrFile != null) {

                            if (appendStderr) {

                                pb.redirectError(ProcessBuilder.Redirect.appendTo(new File(stderrFile)));

                            } else {
                                pb.redirectError(ProcessBuilder.Redirect.to(new File(stderrFile)));
                            }

                        } else {
                            pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                        }

                        Process process = pb.start();
                        if (background) {

                            int jobNumber = getNextJobNumber(jobs);
                            System.out.println("[" + jobNumber + "] " + process.pid());

                            jobs.add(new Job(jobNumber, process.pid(), command, "Running", process));

                        } else {

                            process.waitFor();
                        }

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
