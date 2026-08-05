/* Authored by iqbserve.de */
package spring.jps.sample;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import spring.jps.JsonTool;
import spring.jps.comp.ExtensionHandler.ExtensionInstanceContext;
import spring.jps.comp.ExtensionHandler.ExtensionInstanceContext.WebServiceProcessingFunction;
import spring.jps.comp.ExtensionHandler.ExtensionInstanceContext.WebServiceProcessor;
import spring.jps.webapi.WebServiceRegistry.WebServiceEndpoint;

/**
 */
public class DBConnectionExtension {
    protected static final String StatusOk = "ok";
    protected static final String StatusError = "error";

    protected static final String apiRoot = "${jps.webservice.url.root}/service/";

    protected ExtensionInstanceContext ctx;
    protected JsonTool jsonTool;
    protected Map<String, DbConnectionDef> connectionMap;
    protected Path dataFile;
    protected Charset encoding;
    protected WebServiceProcessor<DbConnectionRequest, DbConnectionResponse> wsp;

    public DBConnectionExtension(ExtensionInstanceContext pCtx) throws IOException {
        this.ctx = pCtx;
        this.dataFile = Paths.get(ctx.getDataPath().toString(), "db-connections.json");
        this.jsonTool = ctx.getJsonTool();
        this.encoding = ctx.getEncoding();
        this.wsp = new WebServiceProcessor<>(
                jsonTool, DbConnectionRequest.class,
                DbConnectionResponse::new,
                DbConnectionResponse::setStatusError);
        this.loadConnections();
    }

    /********************************************************************************/
    /* API */
    /********************************************************************************/
    /**
     */
    @WebServiceEndpoint(path = apiRoot + "get-db-connections")
    public String getDbConnections(String pJsonRequest) {
        return doProcessing(pJsonRequest, (request, response) -> {

            response.addAllConnections(connectionMap);
            return response.setStatusOk();
        });
    }

    /**
     */
    @WebServiceEndpoint(path = apiRoot + "save-db-connections")
    public String saveDbConnections(String pJsonRequest) {
        return doProcessing(pJsonRequest, (request, response) -> {

            for (DbConnectionDef def : request.getConnections()) {
                connectionMap.put(def.getName(), def);
            }
            saveConnections();
            return response.setStatusOk();
        });
    }

    /**
     */
    @WebServiceEndpoint(path = apiRoot + "delete-db-connections")
    public String deleteDbConnections(String pJsonRequest) {
        return doProcessing(pJsonRequest, (request, response) -> {

            for (DbConnectionDef def : request.getConnections()) {
                connectionMap.remove(def.getName());
            }
            saveConnections();
            return response.setStatusOk();
        });
    }

    /********************************************************************************/
    /********************************************************************************/
    /**
     * Implements standard request processing with json string in/out.
     */
    protected String doProcessing(String request,
            WebServiceProcessingFunction<DbConnectionRequest, DbConnectionResponse> function) {
        return this.wsp.doProcessing(request, function);
    }

    /**
     */
    protected void loadConnections() throws IOException {
        connectionMap = new LinkedHashMap<>();
        DbConnectionDef[] data = new DbConnectionDef[] {};

        if (Files.exists(dataFile)) {
            String jsonStr = new String(Files.readAllBytes(dataFile), encoding);
            data = jsonTool.toObject(jsonStr, DbConnectionDef[].class);
            for (DbConnectionDef def : data) {
                connectionMap.put(def.getName(), def);
            }
        } else {
            createDemoData();
            saveConnections();
        }
    }

    /**
     */
    protected void saveConnections() throws IOException {
        try {
            Files.writeString(dataFile, jsonTool.toPrettyString(connectionMap.values()), encoding,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (Throwable t) {
            throw new IOException(String.format("Could not save connections [%s]", t.getClass().getSimpleName()), t);
        }
    }

    /**
     */
    protected void createDemoData() {
        List<DbConnectionDef> lDefList = new ArrayList<>();
        lDefList.add(new DbConnectionDef()
                .setName("Oracle Test-Server")
                .setType("oracle")
                .setUrl("jdbc:oracle:thin:@TS-ORA:1521/XEPDB1")
                .setUser("admin"));
        lDefList.add(new DbConnectionDef()
                .setName("MySQL Development-Server")
                .setType("mysql")
                .setUrl("jdbc:mysql://DS-MSQL:3306/DVLPDB3")
                .setUser("devel"));
        for (DbConnectionDef def : lDefList) {
            connectionMap.put(def.getName(), def);
        }
    }

    /********************************************************************************/
    /* DATA TYPES */
    /********************************************************************************/

    /**
     */
    public static class DbConnectionRequest {
        private List<DbConnectionDef> connections = new ArrayList<>();

        public List<DbConnectionDef> getConnections() {
            return connections;
        }
    }

    /**
     */
    public static class DbConnectionResponse {
        private List<DbConnectionDef> connections = new ArrayList<>();
        private String status = "";
        private String error = "";

        private DbConnectionResponse setStatus(String status) {
            this.status = status;
            return this;
        }

        public DbConnectionResponse setStatusOk() {
            return setStatus(StatusOk);
        }

        public DbConnectionResponse setStatusError(String pErrorMsg) {
            error = pErrorMsg;
            return setStatus(StatusError);
        }

        public DbConnectionResponse addConnection(DbConnectionDef pDef) {
            connections.add(pDef);
            return this;
        }

        public DbConnectionResponse addAllConnections(Map<String, DbConnectionDef> pConnections) {
            connections.addAll(pConnections.values());
            return this;
        }

        public List<DbConnectionDef> getConnections() {
            return connections;
        }

        public String getStatus() {
            return status;
        }

        public String getError() {
            return error;
        }
    }

    /**
     */
    public static class DbConnectionDef {
        protected String name;
        protected String type;
        protected String url;
        protected String user;
        protected String owner;

        public String getName() {
            return name;
        }

        public DbConnectionDef setName(String name) {
            this.name = name;
            return this;
        }

        public String getType() {
            return type;
        }

        public DbConnectionDef setType(String type) {
            this.type = type;
            return this;
        }

        public String getUrl() {
            return url;
        }

        public DbConnectionDef setUrl(String url) {
            this.url = url;
            return this;
        }

        public String getUser() {
            return user;
        }

        public DbConnectionDef setUser(String user) {
            this.user = user;
            return this;
        }

        public String getOwner() {
            return owner;
        }

        public DbConnectionDef setOwner(String owner) {
            this.owner = owner;
            return this;
        }
    }
}
