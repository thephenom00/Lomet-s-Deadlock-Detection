package v2.process;

import v2.base.Address;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;
import java.util.Map;

public interface ProcessInterface extends Remote {
    void requestResource(List<String> resources) throws RemoteException, InterruptedException;
    void holdRequest(boolean checkDeadlock) throws RemoteException, InterruptedException;
    void releaseAllResources() throws RemoteException, InterruptedException;
    void updateResourceRequests(Map<Long, List<String>> resourceRequests) throws RemoteException;
    void updateResourceHolders(Map<String, Long> resourceHolders) throws RemoteException;
    void updateWaitForGraph(Map<Long, List<Long>> wfg) throws RemoteException;
    void updateTopology(Map<Long, Address> updatedNodes) throws RemoteException;
    void removeFromGraphs(Long processId) throws RemoteException;
    Map<Long, Address> registerNode(Long processId, Address newNode) throws RemoteException;
    ProcessInterface getRMIProxy(Address address) throws RemoteException;
    Address getAddress() throws RemoteException;
    Map<Long, Address> getAllProcesses() throws RemoteException;
}
