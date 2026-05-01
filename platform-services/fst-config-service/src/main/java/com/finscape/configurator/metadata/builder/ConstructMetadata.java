package com.finscape.configurator.metadata.builder;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.net.URLConnection;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import jakarta.xml.bind.annotation.XmlElement;

import org.ow2.easywsdl.wsdl.WSDLFactory;
import org.ow2.easywsdl.wsdl.api.Binding;
import org.ow2.easywsdl.wsdl.api.BindingOperation;
import org.ow2.easywsdl.wsdl.api.Description;
import org.ow2.easywsdl.wsdl.api.Service;
import org.ow2.easywsdl.wsdl.api.WSDLReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.xml.sax.InputSource;

import com.finscape.commonlib.model.FieldList;
import com.finscape.commonlib.model.Operation;
import com.finscape.commonlib.model.ServiceDefinition;
import com.finscape.commonlib.model.ServiceType;


public class ConstructMetadata {
	Logger logger = LoggerFactory.getLogger(ConstructMetadata.class);
	public Class<?> loadClass(File directory, String classpath) throws ClassNotFoundException {
		for (File jar : directory.listFiles()) {
			try {
				ClassLoader loader = URLClassLoader.newInstance(new URL[] { jar.toURI().toURL() }, getClass().getClassLoader());
				return Class.forName(classpath, true, loader);
			} catch (ClassNotFoundException e) {
				continue;
			} catch (MalformedURLException e) {
				e.printStackTrace();
			}
		}
		throw new ClassNotFoundException("Class " + classpath + " wasn't found in directory " + directory);
	}
	
	public void generateApplicationJars(String commandFile, String packageName, String folderPath, String serviceName, String schemaLocation, String applicationJarPath, double version) throws IOException {
		String schemaFile = schemaLocation;
		boolean  isFileCreated = new File(applicationJarPath + "/" + serviceName+"_"+version).mkdir();
		if(isFileCreated){
			logger.info("Created folder "+applicationJarPath + "/" + serviceName+"_"+version);
			if (schemaLocation != null && (schemaLocation.startsWith("http") || schemaLocation.startsWith("https"))) {
				schemaFile = applicationJarPath + "/" + serviceName+"_"+version + "/" + serviceName + ".xsd";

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
				logger.info("Created xsd file :: "+schemaFile);
				logger.info("Started executing process");
				ProcessBuilder pb = new ProcessBuilder(commandFile, packageName, folderPath, serviceName+"_"+version, schemaFile, applicationJarPath);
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
						logger.info(line);
//            System.out.println("</ERROR>");
					int exitVal = proc.waitFor();
					logger.info("Process exitValue: " + exitVal);
				} catch (IOException e) {
					e.printStackTrace();
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
				logger.info("Completed executing process");
			}
		}
	}

	
	public void generateApplicationJarsISO(String commandFile, String serviceName, double version, String applicationJarPath) throws IOException {

		generateServiceFolder("", serviceName + "_" + version, applicationJarPath);

		ProcessBuilder pb = new ProcessBuilder(commandFile, applicationJarPath, serviceName + "_" + version, "iso8583.jar");
		pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
		Process proc;
		try {
			proc = pb.start();
			InputStream stderr = proc.getErrorStream();
			InputStreamReader isr = new InputStreamReader(stderr);
			BufferedReader br = new BufferedReader(isr);
			String line = null;
			while ((line = br.readLine()) != null) {
				logger.info(line);
			}
			int exitVal = proc.waitFor();
			logger.info("Process exitValue: " + exitVal);
		} catch (IOException e) {
			e.printStackTrace();
		} catch (InterruptedException e) {
			e.printStackTrace();
		}
		logger.info("Completed executing process");
	}

	public void generateApplicationJson(String commandFile, String serviceName, String applicationJarPath, String jsonReqPath, String jsonReqPackageName, String jsonReqFolder, String jsonResPath, String jsonResPackageName, String jsonResFolder) {
		ProcessBuilder pb = new ProcessBuilder(commandFile, serviceName, applicationJarPath, jsonReqPath, jsonReqPackageName, jsonReqFolder, jsonResPath, jsonResPackageName, jsonResFolder);
		pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
		Process p;
		try {
			p = pb.start();
			p.waitFor();
		} catch (IOException e) {
			e.printStackTrace();
		} catch (InterruptedException e) {
			e.printStackTrace();
		}
	}

	public void generateBasicMetadata(String applicationFolder, String jarFileLocation, String wsdlLocation, ServiceDefinition serviceDefinition) throws Exception {
		ZipInputStream zip = null;
		try {
			jarFileLocation = "file:///"+ jarFileLocation;
			URL jarURL = new URL(jarFileLocation);
			FileInputStream fin = new FileInputStream(new File(jarURL.getFile()));
			zip = new ZipInputStream(fin);
			if (wsdlLocation != null) {
				WSDLReader reader = WSDLFactory.newInstance().newWSDLReader();
				Description desc = null;
				if (wsdlLocation.startsWith("http") || wsdlLocation.startsWith("https")) {
					desc = reader.read(new URL(wsdlLocation));
				} else {
					desc = reader.read(new InputSource(new FileInputStream(new File(wsdlLocation))));
				}
				Service service = desc.getServices().get(0);
				
				serviceDefinition.setEndpointURL(service.getEndpoints().get(0).getAddress());
				
				List<Binding> bindings = desc.getBindings();
				List<String> operationsList = new ArrayList<String>();
				Set<Operation> operations = new HashSet<Operation>();
				for (Binding binding : bindings) {
					List<BindingOperation> operationList = binding.getBindingOperations();
					for (BindingOperation bOperation: operationList) {
						if (!operationsList.contains(bOperation.getOperation().getQName().getLocalPart())) {
							Operation operation = new Operation();
							operation.setOperationId(UUID.randomUUID().toString());
							operation.setServicedefinition_serviceid(serviceDefinition.getServiceID());;
							operation.setName(bOperation.getOperation().getQName().getLocalPart());
							operation.setSoapAction(bOperation.getSoapAction());
							operations.add(operation);
							operationsList.add(bOperation.getQName().getLocalPart());
						}
					}
				}
				serviceDefinition.setOperations(operations);
			}
			String classes = "";
			for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
				if (!entry.isDirectory() && entry.getName().endsWith(".class")) {
					String className = entry.getName().replace('/', '.');
					className = className.substring(0, className.length() - ".class".length());
					if (!className.contains("package-info")) {
						Class<?> cls = loadClass(new File(applicationFolder + "/" + serviceDefinition.getName()+"_"+serviceDefinition.getVersion()), className);
						if (serviceDefinition.getServiceType().equals(ServiceType.JSON2SOAP) && cls.getAnnotation(jakarta.xml.bind.annotation.XmlRootElement.class) != null) {
							classes += className.substring(className.lastIndexOf('.')+1) + ",";
						} else if (!serviceDefinition.getServiceType().equals(ServiceType.JSON2SOAP)) {
							classes += className.substring(className.lastIndexOf('.')+1) + ",";
						}
					}
				}
			}
			if (classes.length() > 0) {
				serviceDefinition.setClasses(classes.substring(0, classes.length() - 1));
			}
		} finally {
			if (zip != null) {
				zip.close();
			}
		}
	}
	
	public void generateBasicMetadataForJSON(String classFolder, String jarFileLocation, ServiceDefinition serviceDefinition) throws Exception {
		jarFileLocation = "file:///"+ jarFileLocation;
		URL jarURL = new URL(jarFileLocation);
		FileInputStream fin = new FileInputStream(new File(jarURL.getFile()));
		try (ZipInputStream zip = new ZipInputStream(fin)) {
			String requestJSONClass = "";
			String responseJSONClass = "";
			for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
				if (!entry.isDirectory() && entry.getName().endsWith(".class")) {
					String className = entry.getName().replace('/', '.');
					className = className.substring(0, className.length() - ".class".length());
					if (className.contains("com.tek.esb.dto.req")) {
						requestJSONClass += className + ",";
					} else if (className.contains("com.tek.esb.dto.res")) {
						responseJSONClass += className + ",";
					}
				}
			}
			if (requestJSONClass.length() > 0) {
				serviceDefinition.setRequestJSONclasses(requestJSONClass.substring(0, requestJSONClass.length() - 1));
			}
			if (responseJSONClass.length() > 0) {
				serviceDefinition.setResponseJSONclasses(responseJSONClass.substring(0, responseJSONClass.length() - 1));
			}
		}
	}


	public Set<FieldList> processClassMetadata(String applicationJarPath, String serviceName, Class<?> cls, FieldList parentField, String source, String path, boolean output, double version) throws Exception {
		Field[] fields = cls.getDeclaredFields();
		Set<FieldList> fieldList = new LinkedHashSet<FieldList>();
		for (Field field : fields) {
			path = "";
			FieldList f1 = new FieldList();
			f1.setID(UUID.randomUUID().toString());
			
			if (field.getAnnotation(XmlElement.class) != null) {
				String xmlElementName = ((XmlElement) field.getAnnotation(XmlElement.class)).name();
				
				if(!xmlElementName.contains("-"))
					f1.setName(field.getName());
				else if(xmlElementName.contains("-"))
					f1.setName(xmlElementName.replace("-", ""));
			} else {
				f1.setName(field.getName());
			}
			
			//f1.setName(field.getName());
			if (parentField != null) {
				if (source.equalsIgnoreCase("XSD")) {
					path = parentField.getName();
				}
				f1.setPath(path);
			} else {
				if (source.equalsIgnoreCase("XSD")) {
					path += f1.getName();
				}
			}
			if (field.getAnnotation(XmlElement.class) != null && ((XmlElement) field.getAnnotation(XmlElement.class)).required()) {
				f1.setRequired(Boolean.TRUE);
			}
			File folderLoc = new File(applicationJarPath +"/" + serviceName+"_"+version);
			if (output) {
				folderLoc = new File(applicationJarPath +"/" + serviceName+"_"+version + "/output");
			}
			Class<?> fieldObj = loadClass(folderLoc, field.getType().getName());
			if ((field.getType().getName().startsWith("com.") || field.getType().getName().startsWith("org.") || field.getType().getName().indexOf("java.util.List") >= 0) && !fieldObj.isEnum()) {
				String className1 = field.getType().getName();
				if (field.getType().getName().indexOf("java.util.List") >= 0) {
					className1 = ((ParameterizedType)field.getGenericType()).getActualTypeArguments()[0].getTypeName();
				}
				f1.setType(className1);
				Class<?> cls1 = loadClass(folderLoc, className1);
				Set<FieldList> childFieldList = processClassMetadata(applicationJarPath, serviceName, cls1, f1, source, path, output, version);
				f1.setChildren(childFieldList);
			} else {
				if (field.getType().getName().equalsIgnoreCase("int")) {
					f1.setType("java.lang.Integer");
				} else {
					f1.setType(field.getType().getName());
				}
			}
			fieldList.add(f1);
		}
		return fieldList;
	}

	public void generateServiceFolder(String property, String name, String applicationJarPath) {
		new File(applicationJarPath + "/" + name).mkdir();
	}
}