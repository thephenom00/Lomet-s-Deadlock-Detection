package v2;

import v2.base.Address;
import v2.process.Process;

import java.rmi.RemoteException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class HealthChecker implements Runnable{
    public Process process;
    private boolean running = true;

    public HealthChecker(Process process) {
        this.process = process;
    }

    @Override
    public void run() {

        while (running) {
            Map<Long, Address> processesCopy = new HashMap<>(process.allProcesses);
            for (Map.Entry<Long, Address> entry : processesCopy.entrySet()) {
                Long processId = entry.getKey();
                Address address = entry.getValue();

                if (!(address.hostname.equals(process.myAddress.hostname) && address.port.equals(process.myAddress.port))) {
                    try {
                        process.myMessageReceiver.getRMIProxy(address);
                    } catch (RemoteException e) {
                        process.leaveNetwork(processId);
                        try {
                            process.myMessageReceiver.removeFromGraphs(processId);
                        } catch (RemoteException ex) {
                            throw new RuntimeException(ex);
                        }
                    }
                }
            }

            try {
                TimeUnit.SECONDS.sleep(3);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
    }

    public void stop() {
        running = false;
    }
}
