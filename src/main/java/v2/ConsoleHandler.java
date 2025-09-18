package v2;

import v2.process.Process;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

public class ConsoleHandler implements Runnable {

    private boolean reading = true;
    private BufferedReader reader = null;
    private PrintStream out = System.out;
    private PrintStream err = System.err;
    private Process myProcess;

    public ConsoleHandler(Process myProcess) {
        this.myProcess = myProcess;
        reader = new BufferedReader(new InputStreamReader(System.in));
    }

    private void parse_commandline(String commandline) {
        if (commandline.equals("s")) {
            myProcess.printStatus();
        } else if (commandline.equals("a")) {
            myProcess.printRegisteredProcesses();
        } else if (commandline.equals("add")) {
            myProcess.printAddress();
        } else if (commandline.equals("id")) {
            myProcess.printId();
        } else if (commandline.startsWith("r")) {
            myProcess.printResourceRequests();
        } else if (commandline.startsWith("h")) {
            myProcess.printResourceHolders();
        } else if (commandline.equals("?")) {
            System.out.print("? - this help");
            System.out.print("h - send Hello message to all neighbours");
            System.out.print("s - print node status");
            System.out.print("all - print all registered processes");
        } else {
            System.out.print("Unrecognized command.");
        }
    }


    @Override
    public void run() {
        String commandline = "";
        while (reading == true) {
            commandline = "";
            System.out.print("\ncmd > ");
            try {
                commandline = reader.readLine();
                parse_commandline(commandline);
            } catch (IOException e) {
                err.println("ConsoleHandler - error in rading console input.");
                e.printStackTrace();
                reading = false;
            }
        }
        System.out.println("Closing ConsoleHandler.");
    }

    public void stop() {
        this.reading = false;
        System.out.println("ConsoleHandler has been stopped.");
    }
}
