package v2;

import v2.base.Address;
import v2.process.Process;
import v2.process.ProcessInterface;

import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

public class MessageReceiver implements ProcessInterface {
    private final Process process;

    public MessageReceiver(Process process) {
        this.process = process;
    }

    @Override
    public void requestResource(List<String> resources) throws RemoteException, InterruptedException {
        System.out.println("Process " + process + " is requesting resources: " + resources);
        process.resourceRequests.putIfAbsent(process.processId, new ArrayList<>());
        process.resourceRequests.get(process.processId).addAll(resources);

        for (Address address : process.allProcesses.values()) {
            ProcessInterface processProxy = getRMIProxy(address);
            processProxy.updateResourceRequests(process.resourceRequests);
        }

        holdRequest(true);
    }

    @Override
    public void holdRequest(boolean checkDeadlock) throws RemoteException, InterruptedException {
        List<String> resourcesCopy = new ArrayList<>(process.resourceRequests.get(process.processId));

        for (String resourceId : resourcesCopy) {
            Long owner = process.resourceHolders.get(resourceId);

            while (owner != null && owner != process.processId) {
                System.out.println("Process " + process.processId + " is waiting for resource " + resourceId + " held by Process " + owner);

                if (checkDeadlock) {
                    process.waitForGraph.putIfAbsent(process.processId, new ArrayList<>());
                    if (!process.waitForGraph.get(process.processId).contains(owner)) {
                        process.waitForGraph.get(process.processId).add(owner);
                    }

                    if (isDeadlocked()) {
                        System.err.println("DEADLOCK DETECTED");
                        releaseAllResources();
                        return;
                    } else {
                        for (Address address : process.allProcesses.values()) {
                            ProcessInterface processProxy = getRMIProxy(address);
                            processProxy.updateWaitForGraph(process.waitForGraph);
                        }
                    }
                }

                owner = process.resourceHolders.get(resourceId);

                TimeUnit.SECONDS.sleep(6);
            }

            if (owner == null) {
                process.resourceRequests.get(process.processId).remove(resourceId); // remove resource from requests
                process.resourceHolders.put(resourceId, process.processId); // start holding resource

                // Update topology
                for (Address address : process.allProcesses.values()) {
                    ProcessInterface processProxy = getRMIProxy(address);
                    processProxy.updateResourceRequests(process.resourceRequests);
                    processProxy.updateResourceHolders(process.resourceHolders);
                }

                System.out.println(process.processId + " is holding resource " + resourceId);
                TimeUnit.SECONDS.sleep(12);
                System.out.println(process.processId + " finished holding resource " + resourceId);

                // Remove all resources from process if all resources are acquired
                if (process.resourceRequests.get(process.processId).isEmpty()) {
                    process.resourceHolders.entrySet().removeIf(entry -> entry.getValue().equals(process.processId));

                    for (Address address : process.allProcesses.values()) {
                        ProcessInterface processProxy = getRMIProxy(address);
                        processProxy.updateResourceHolders(process.resourceHolders);
                    }
                    System.out.println(process.processId + " has acquired all resources.");
                }
            }
        }
    }

    public void releaseAllResources() throws RemoteException, InterruptedException {
        System.out.println("Process " + process.processId + " is releasing all resources to avoid deadlock.");

        List<String> releasedResources = new ArrayList<>();

        for (Map.Entry<String, Long> entry : process.resourceHolders.entrySet()) {
            if (entry.getValue().equals(process.processId)) {
                releasedResources.add(entry.getKey());
            }
        }

        for (String resource : releasedResources) {
            process.resourceHolders.remove(resource);
        }

        for (Address address : process.allProcesses.values()) {
            ProcessInterface processProxy = getRMIProxy(address);
            processProxy.updateResourceHolders(process.resourceHolders);
        }

        System.out.println("Process " + process.processId + " has released resources: " + releasedResources);

        for (String resource : releasedResources) {
            process.resourceRequests.putIfAbsent(process.processId, new ArrayList<>());
            process.resourceRequests.get(process.processId).add(resource);
        }

        for (Address address : process.allProcesses.values()) {
            ProcessInterface processProxy = getRMIProxy(address);
            processProxy.updateResourceRequests(process.resourceRequests);
        }

        holdRequest(false);

    }


    public ProcessInterface getRMIProxy(Address address) throws RemoteException {
        if (address.compareTo(process.myAddress) == 0 ) return this;
        else {
            try {
                Registry registry = LocateRegistry.getRegistry(address.hostname, address.port);
                return (ProcessInterface) registry.lookup(Process.COMM_INTERFACE_NAME);
            } catch (NotBoundException nbe) {
                throw new RemoteException(nbe.getMessage());
            }
        }
    }

    @Override
    public Address getAddress() throws RemoteException {
        return process.myAddress;
    }

    @Override
    public Map<Long, Address> getAllProcesses() throws RemoteException {
        return process.allProcesses;
    }

    @Override
    public void removeFromGraphs(Long processId) throws RemoteException {
        process.resourceRequests.remove(processId);
        process.resourceHolders.values().removeIf(holder -> holder.equals(processId));

        process.waitForGraph.remove(processId);

        for (List<Long> dependencies : process.waitForGraph.values()) {
            dependencies.remove(processId);
        }

        for (Address address : process.allProcesses.values()) {
            ProcessInterface processProxy = getRMIProxy(address);
            processProxy.updateResourceRequests(process.resourceRequests);
            processProxy.updateResourceHolders(process.resourceHolders);
            processProxy.updateWaitForGraph(process.waitForGraph);
        }
    }

    @Override
    public void updateResourceRequests(Map<Long, List<String>> resourceRequests) throws RemoteException {
        HashMap<Long, List<String>> copy = new HashMap<>(resourceRequests);
        process.resourceRequests.clear();
        process.resourceRequests.putAll(copy);
    }

    @Override
    public void updateResourceHolders(Map<String, Long> resourceHolders) throws RemoteException {
        HashMap<String, Long> copy = new HashMap<>(resourceHolders);
        process.resourceHolders.clear();
        process.resourceHolders.putAll(copy);
    }

    @Override
    public void updateWaitForGraph(Map<Long, List<Long>> waitForGraph) throws RemoteException {
        HashMap<Long, List<Long>> copy = new HashMap<>(waitForGraph);
        process.waitForGraph.clear();
        process.waitForGraph.putAll(copy);
    }

    public boolean isDeadlocked() {
        Set<Long> visited = new HashSet<>();
        Set<Long> stack = new HashSet<>();

        for (Long processId : process.waitForGraph.keySet()) {
            if (!visited.contains(processId)) {
                if (hasCycle(processId, visited, stack)) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean hasCycle(Long processId, Set<Long> visited, Set<Long> stack) {
        visited.add(processId);
        stack.add(processId);

        List<Long> dependencies = process.waitForGraph.get(processId);

        if (dependencies == null) {
            return false;
        }

        for (Long dependency : dependencies) {
            if (!visited.contains(dependency)) {
                if (hasCycle(dependency, visited, stack)) {
                    return true;
                }
            } else if (stack.contains(dependency)) {
                return true;
            }
        }

        stack.remove(processId);
        return false;
    }

    @Override
    public Map<Long, Address> registerNode(Long processId, Address newNode) throws RemoteException {
        process.allProcesses.put(processId, newNode);
        return new HashMap<>(process.allProcesses);
    }

    @Override
    public void updateTopology(Map<Long, Address> updatedNodes) throws RemoteException {
        process.allProcesses.keySet().removeIf(nodeId -> !updatedNodes.containsKey(nodeId));
        process.allProcesses.putAll(updatedNodes);
    }

    @Override
    public String toString() {
        return "MessageReceiver{" +
                "process=" + process +
                '}';
    }
}
