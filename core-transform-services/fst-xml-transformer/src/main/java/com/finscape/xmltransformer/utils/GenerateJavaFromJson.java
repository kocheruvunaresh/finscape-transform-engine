package com.finscape.xmltransformer.utils;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;

import org.jsonschema2pojo.DefaultGenerationConfig;
import org.jsonschema2pojo.GenerationConfig;
import org.jsonschema2pojo.Jackson2Annotator;
import org.jsonschema2pojo.SchemaGenerator;
import org.jsonschema2pojo.SchemaMapper;
import org.jsonschema2pojo.SchemaStore;
import org.jsonschema2pojo.SourceType;
import org.jsonschema2pojo.rules.RuleFactory;
import org.jsonschema2pojo.rules.SchemaRule;

import com.sun.codemodel.JCodeModel;

public class GenerateJavaFromJson {

    private File classesDir;
    private File sourceDir;

   // @Autowired
   // Environment env;

    public void createJavaFromJson(String serviceName,String operationName,String serviceVersion,String jsonString,String filePath,String commandFile,String applicationJarFileLocation) {
        boolean existsJsonFile=false;
        String packageName = "com.finscape.xmltransformer.dto";
        System.out.println("Service Version in create JAva "+serviceVersion);
        try {
            File inputJson=new File(filePath + "/" + serviceName + "/" + serviceVersion + "/" + operationName + "/" + operationName + ".json");
            File outputPojoDirectory = new File(filePath + "/" + serviceName + "/" + serviceVersion + "/" + operationName);
            File tempFile = new File(filePath + "/"+serviceName+"/"+serviceVersion +"/"+operationName+ "/"+operationName+".json");
            existsJsonFile = tempFile.exists();
            System.out.println("File Exist"+existsJsonFile);
            if(!existsJsonFile) {
                System.out.println("File Exist in side not "+existsJsonFile);
                Files.createDirectories(Paths.get(filePath + "/" + serviceName + "/" + serviceVersion+ "/" + operationName));
                Files.write(Paths.get(filePath + "/" + serviceName + "/" + serviceVersion + "/" + operationName + "/" + operationName + ".json"), jsonString.getBytes());

                convert2JSON(inputJson.toURI().toURL(), outputPojoDirectory, packageName, inputJson.getName().replace(".json", ""));
                setClassesDir(new File(filePath + "/" + serviceName + "/" + serviceVersion + "/" + operationName));
                setSourceDir(new File(filePath + "/" + serviceName + "/" + serviceVersion + "/" + operationName+"/com/finscape/json2xml/dto"));
                compile1();
                generateApplicationJars(commandFile,"","",serviceName,"",applicationJarFileLocation,operationName,serviceVersion);
            }
            //generateApplicationJars("","","","","","");
        }catch(Exception e)
        {
            System.out.println(e.getStackTrace());
        }


    }

    public static void compile(Path javaPath, String[] fileList) {
        for (String fileName : fileList) {
            Path fullPath = Paths.get(javaPath.toString(), fileName);

            JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
            compiler.run(null, null, null, fullPath.toString());
        }
    }

    public void convert2JSON(URL inputJson, File outputPojoDirectory, String packageName, String className) throws IOException {
        JCodeModel codeModel = new JCodeModel();

        SchemaRule schemaRule;
        URL source = inputJson;
        GenerationConfig config = new DefaultGenerationConfig() {
            @Override
            public boolean isGenerateBuilders() { // set config option by overriding method
                return true;
            }

            public SourceType getSourceType() {
                return SourceType.JSON;
            }
        };

        RuleFactory ruleFactory = new RuleFactory(config, new Jackson2Annotator(config), new SchemaStore());
        //   SchemaMapper mapper = new SchemaMapper(new RuleFactory(config, new Jackson2Annotator(config), new SchemaStore()), new SchemaGenerator());
        SchemaMapper mapper = new SchemaMapper(ruleFactory, new SchemaGenerator());
        mapper.generate(codeModel, className, packageName, source);
        codeModel.build(outputPojoDirectory);
        //String str[] = new String[]{}

        // File path = new File("D:\\Softwares\\json2pojotest\\src\\main\\resources\\convertedPojo.com.finscape.xmltransformer.dto");
        // Path javaPath =Paths.get("D:\\Softwares\\json2pojotest\\src\\main\\resources\\convertedPojo\\com\\finscape\\paytm\\dto");
        //compile(javaPath,new String[]{"Merchants.java","OnLineFTRequest.java","Payment.java"});
        //  compile(javaPath,new String[]{"*.java"});


    }

    public void compile1() throws Exception {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<JavaFileObject>();
        StandardJavaFileManager fileManager = compiler.getStandardFileManager(diagnostics, Locale.getDefault(), null);
        List<JavaFileObject> javaObjects = scanRecursivelyForJavaObjects(sourceDir, fileManager);

        if (javaObjects.size() == 0) {
            throw new Exception("There are no source files to compile in " + sourceDir.getAbsolutePath());
        }
        String[] compileOptions = new String[]{"-d", classesDir.getAbsolutePath()};
        Iterable<String> compilationOptions = Arrays.asList(compileOptions);

        JavaCompiler.CompilationTask compilerTask = compiler.getTask(null, fileManager, diagnostics, compilationOptions, null, javaObjects);

        if (!compilerTask.call()) {
            for (Diagnostic<?> diagnostic : diagnostics.getDiagnostics()) {
                System.err.format("Error on line %d in %s", diagnostic.getLineNumber(), diagnostic);
            }
            throw new Exception("Could not compile project");
        }
    }

    private List<JavaFileObject> scanRecursivelyForJavaObjects(File dir, StandardJavaFileManager fileManager) {
        List<JavaFileObject> javaObjects = new LinkedList<JavaFileObject>();
        File[] files = dir.listFiles();
        for (File file : files) {
            if (file.isDirectory()) {
                javaObjects.addAll(scanRecursivelyForJavaObjects(file, fileManager));
            } else if (file.isFile() && file.getName().toLowerCase().endsWith(".java")) {
                javaObjects.add(readJavaObject(file, fileManager));
            }
        }
        return javaObjects;
    }


    private JavaFileObject readJavaObject(File file, StandardJavaFileManager fileManager) {
        Iterable<? extends JavaFileObject> javaFileObjects = fileManager.getJavaFileObjects(file);
        Iterator<? extends JavaFileObject> it = javaFileObjects.iterator();
        if (it.hasNext()) {
            return it.next();
        }
        throw new RuntimeException("Could not load " + file.getAbsolutePath() + " java file object");
    }

    public File getClassesDir() {
        return classesDir;
    }

    public void setClassesDir(File classesDir) {
        this.classesDir = classesDir;
    }

    public File getSourceDir() {
        return sourceDir;
    }

    public void setSourceDir(File sourceDir) {
        this.sourceDir = sourceDir;
    }
/*
    D:\finscape\sourcerepository\git\baseapimanager\configurator>cd D:/finscape/sourcerepository/git/baseapimanager/configurator/applicationJars/FCUBSRTService

    D:\finscape\sourcerepository\git\baseapimanager\configurator\applicationJars\FCUBSRTService>mkdir classes

    D:\finscape\sourcerepository\git\baseapimanager\configurator\applicationJars\FCUBSRTService>xjc -p com.ofss.fcubs.service.FCUBSRTService D:/finscape/sourcerepository/git/baseapimanager/configurator/applicationJars/FCUBSRTService/FCUBSRTService.xsd
    */
    /*


    cd %5/%3
mkdir classes
xjc -p %1 %4
javac %5/%3/%2/*.java -d %5/%3/classes
cd classes
jar -cvf %3.jar META-INF .
move %3.jar ..
echo process completed.
     */
    public void generateApplicationJars(String commandFile, String packageName, String folderPath, String serviceName, String schemaLocation, String applicationJarPath,String operationName,String serviceVersion) throws IOException {

        String schemaFile = schemaLocation;
       // commandFile="D:\\Finscape\\ProjectSources\\Json2Xml\\bin\\generateService.bat";
        packageName="com\\finscape\\json2xml\\dto";
        folderPath="com\\finscape\\json2xml\\dto";
        //serviceName="JsontoXML";
        schemaFile="JsontoXML";
        //operationName="merchantLookup";
      //  applicationJarPath="D:\\Finscape\\ProjectSources\\Json2Xml\\applicationJars";
       // applicationJarPath="applicationJars";
       /* boolean  isFileCreated = new File(applicationJarPath + "/" + serviceName).mkdir();
        if(isFileCreated){
            logger.info("Created folder "+applicationJarPath + "/" + serviceName);
            if (schemaLocation != null && (schemaLocation.startsWith("http") || schemaLocation.startsWith("https"))) {
                schemaFile = applicationJarPath + "/" + serviceName + "/" + serviceName + ".xsd";

                URL oracle = new URL(schemaLocation);
                URLConnection yc = oracle.openConnection();
                BufferedReader in = new BufferedReader(new InputStreamReader(
                        yc.getInputStream()));
                BufferedWriter ou = new BufferedWriter(new FileWriter(new File(schemaFile)));
                String inputLine;
                while ((inputLine = in.readLine()) != null)
                    ou.write(inputLine);
                in.close();
                ou.close();
                /*
                 * InputStream inputStream = new URL(schemaLocation).openStream();
                 * FileOutputStream outStream = new FileOutputStream(new File(schemaFile));
                 * byte[] contents = new byte[inputStream.available()]; int length; try {
                 * Thread.sleep(10000); } catch (InterruptedException e) { e.printStackTrace();
                 * } while ((length = inputStream.read(contents)) > 0){
                 * outStream.write(contents, 0, length); } inputStream.close();
                 * outStream.close();
                 */
               // logger.info("Created xsd file :: "+schemaFile);
                //logger.info("Started executing process");
                ProcessBuilder pb = new ProcessBuilder(commandFile, packageName, folderPath, serviceName, schemaFile, applicationJarPath,operationName,serviceVersion);
                pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                Process proc;
                try {
                    proc = pb.start();
                    InputStream stderr = proc.getErrorStream();
                    InputStreamReader isr = new InputStreamReader(stderr);
                    BufferedReader br = new BufferedReader(isr);
                    String line = null;
//            System.out.println("<ERROR>");
                    while ( (line = br.readLine()) != null)
                        System.out.println(line);
//            System.out.println("</ERROR>");
                    int exitVal = proc.waitFor();
                    System.out.println("Process exitValue: " + exitVal);
                } catch (IOException e) {
                    e.printStackTrace();
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
               // logger.info("Completed executing process");
            }
        }



