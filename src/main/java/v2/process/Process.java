package v2.process;

import v2.ApiHandler;
import v2.ConsoleHandler;
import v2.HealthChecker;
import v2.MessageReceiver;
import v2.base.Address;

import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Process implements Runnable {

    public static final String COMM_INTERFACE_NAME = "DSVNode";

    public static Process thisProcess = null;

    private String name = "Unknown";
    private String myIP = "127.0.0.1";
    private int myPort = 2011;

    public Long processId;
    public Address myAddress;
    private ConsoleHandler myConsoleHandler;
    private ApiHandler myAPIHandler;
    private HealthChecker myHealthChecker;

    public ProcessInterface myMessageReceiver;

    public Map<Long, Address> allProcesses = new HashMap<>(); // All processes in the network (ID to Address)
    public Map<Long, List<String>> resourceRequests = new HashMap<>(); // Process ID to Resource IDs
    public Map<String, Long> resourceHolders = new HashMap<>(); // Resource ID to Process IDs
    public Map<Long, List<Long>> waitForGraph = new HashMap<>();

    private static final Logger logger = LoggerFactory.getLogger(Process.class);

    public Process(String[] args) {
        if (args.length == 3) {
            name = args[0];
            myIP = args[1];
            myPort = Integer.parseInt(args[2]);
        } else {
            logger.error("Wrong number of commandline parameters - using default values.");
        }
    }

    @Override
    public void run() {
        processId = generateId(myIP, myPort);
        myAddress = new Address(myIP, myPort);
        allProcesses.put(processId, myAddress); // puts itself
        startMessageReceiver();
        myConsoleHandler = new ConsoleHandler(this);
        myHealthChecker = new HealthChecker(this);
        myAPIHandler = new ApiHandler(this, 5000 + myAddress.port);
        myAPIHandler.start();
        printStatus();

        new Thread(myConsoleHandler).start();
        new Thread(myHealthChecker).start();
        logger.info("Starting process with ID: {}", processId);
    }

    public void joinNetwork(String ip, int port) {
        try {
            logger.info("Joining network at {}:{}", ip, port);
            ProcessInterface otherNodeStub = myMessageReceiver.getRMIProxy(new Address(ip, port));
            Map<Long, Address> receivedNodes = otherNodeStub.registerNode(processId, myAddress);
            allProcesses.putAll(receivedNodes);

            for (Address process : receivedNodes.values()) {
                if (!(process.hostname.equals(myAddress.hostname) && process.port.equals(myAddress.port))) {
                    try {
                        ProcessInterface processStub = myMessageReceiver.getRMIProxy(process);
                        processStub.updateTopology(allProcesses);
                    } catch (RemoteException e) {
                        logger.error("Error while updating network", e);
                    }
                }
            }

        } catch (RemoteException e) {
            logger.error("Error while joining network", e);
            e.printStackTrace();
        }
    }

    public void leaveNetwork(Long processId) {
        allProcesses.remove(processId);

        for (Address process : allProcesses.values()) {
            try {
                ProcessInterface processStub = myMessageReceiver.getRMIProxy(process);
                processStub.updateTopology(allProcesses);
            } catch (RemoteException e) {
                logger.error("Failed to notify process about leaving:", e);
                e.printStackTrace();
            }
        }
    }

    public void removeFromTopology() throws RemoteException {
        logger.info(processId + " is leaving the network");
        leaveNetwork(processId);
        myMessageReceiver.removeFromGraphs(processId);
        stopMessageReceiver();
        myConsoleHandler.stop();
        myHealthChecker.stop();
        myAPIHandler.stop();
        System.exit(0);
    }

    public void requestResource(List<String> resources) {
        try {
            myMessageReceiver.requestResource(resources);
        } catch (RemoteException e) {
            throw new RuntimeException(e);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    public void holdRequests() {
        try {
            myMessageReceiver.holdRequest(true);
        } catch (RemoteException e) {
            throw new RuntimeException(e);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    public void startMessageReceiver() {
        System.setProperty("java.rmi.server.hostname", myAddress.hostname);

        try {
            if (this.myMessageReceiver == null) {
                this.myMessageReceiver = new MessageReceiver(this);
            }

            ProcessInterface skeleton = (ProcessInterface) UnicastRemoteObject.exportObject(this.myMessageReceiver, 40000+myAddress.port);

            Registry registry = null;
            try {
                registry = LocateRegistry.getRegistry(myAddress.port);
                registry.rebind(COMM_INTERFACE_NAME, skeleton);
            } catch (RemoteException re) {
                logger.info("Creating new Registry");
                registry = LocateRegistry.createRegistry(myAddress.port);
                registry.rebind(COMM_INTERFACE_NAME, skeleton);
            }
        } catch (Exception e) {
            logger.error("Starting message listener - something is wrong: " + e.getMessage());
            e.printStackTrace();
        }
        logger.info("Message listener is started ...");
    }

    public void stopMessageReceiver() {
        try {
            if (this.myMessageReceiver != null) {
                Registry registry = LocateRegistry.getRegistry(myAddress.port);
                registry.unbind(COMM_INTERFACE_NAME);
                UnicastRemoteObject.unexportObject(this.myMessageReceiver,false);
                this.myMessageReceiver = null;
            }
        } catch (Exception e) {
            logger.error("Starting message listener - something is wrong: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public Long generateId(String address, int port) {
        // generates  <port><IPv4_dec1><IPv4_dec2><IPv4_dec3><IPv4_dec4>
        String[] array = myIP.split("\\.");
        long id = 0;
        long shift = 0, temp = 0;
        for(int i = 0 ; i < array.length; i++){
            temp = Long.parseLong(array[i]);
            id = (long) (id * 1000);
            id += temp;
        }
        if (id == 0) {
            id = 666000666000l;
        }
        id = id + port*1000000000000l;
        return id;
    }

    @Override
    public String toString() {
        return "Process[id:'"+processId+"', " +
                "nick:'"+name+"', " +
                "myIP:'"+myIP+"', " +
                "myPort:'"+myPort+"', ";
    }

    public String getStatus() {
        return "Status: " + this + " with address " + myAddress + "\n";
    }

    public void printStatus() {
        System.out.println(getStatus());
    }

    public void printRegisteredProcesses() {
        System.out.println("Registered processes: ");
        System.out.println(allProcesses);
    }

    public void printResourceRequests() {
        System.out.println("Resource requests: ");
        System.out.println(resourceRequests);
    }

    public void printResourceHolders() {
        System.out.println("Resource Holders: ");
        System.out.println(resourceHolders);
    }

    public void printId() {
        System.out.println("Process ID: " + processId);
    }

    public void printAddress() {
        System.out.println("Host: " + myAddress.hostname);
        System.out.println("Port: " + myAddress.port);
    }

    public static void main(String[] args) {
        thisProcess = new Process(args);
        thisProcess.run();
    }
}
