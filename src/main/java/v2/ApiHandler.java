package v2;

import io.javalin.Javalin;
import v2.process.Process;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ApiHandler {
    public int port = 7000;
    public Process process = null;
    public Javalin app = null;


    public ApiHandler(Process process, int port) {
        this.process = process;
        this.port = port;
    }

    public void start() {
        System.out.println("Starting API on port: " + this.port);
        this.app = Javalin.create()
                .get("/", ctx -> {
                    ctx.result("Getting status of this node");
                    ctx.result(process.getStatus());
                    ctx.result("All processes: " + process.allProcesses);
                })

                .get("/getResources", ctx -> {
                    Map<String, List<String>> queryParams = ctx.queryParamMap();

                    List<String> resources = new ArrayList<>();
                    queryParams.values().forEach(resources::addAll);
                    process.requestResource(resources);
                })

                .get("/join/{other_node_ip}/{other_node_port}", ctx -> {
                    System.out.println("Joining node: " + ctx.pathParam("other_node_ip") + ":" + ctx.pathParam("other_node_port"));
                    process.joinNetwork(ctx.pathParam("other_node_ip"), Integer.parseInt(ctx.pathParam("other_node_port")));
                    ctx.result("Tried to join to: " + ctx.pathParam("other_node_ip") + " " + ctx.pathParam("other_node_port") + "\n");
                })

                .get("/acquire", ctx -> {
                    process.holdRequests();
                })

                .get("/stop", ctx -> {
                    process.removeFromTopology();
                })
                .start(this.port);
    }

    public void stop() {
        System.out.println("Stopping API on port: " + this.port);
        System.exit(0);
    }


}
