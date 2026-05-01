package com.finscape.xmltransformer.utils;

import freemarker.cache.StringTemplateLoader;
import freemarker.ext.beans.BeansWrapperBuilder;
import freemarker.template.Configuration;
import freemarker.template.Template;

import java.io.IOException;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Map;

public class TemplateManager {

    private Configuration freemarkerConfig;
    //private static final String TEMPLATE_DIRECTORY = "src/main/resources/";
    private static final String TEMPLATE_DIRECTORY = "applicationJars/JsontoXML/1.0/merchantLookup/";
    public TemplateManager() {
        freemarkerConfig = new Configuration(Configuration.VERSION_2_3_23);
        freemarkerConfig.setTagSyntax(Configuration.ANGLE_BRACKET_TAG_SYNTAX);
        freemarkerConfig.setDefaultEncoding("UTF-8");
        freemarkerConfig.setNumberFormat("computer");
        freemarkerConfig.setObjectWrapper(new BeansWrapperBuilder(Configuration.VERSION_2_3_23).build());
        freemarkerConfig.setTemplateLoader(new StringTemplateLoader());
    }

    private Template loadTemplate(String templateName, String templatePath) {
        try {
            System.out.println("templateName -- "+templateName);
            //System.out.println("templatePath -- "+templatePath);
            String templateContent = new String(Files.readAllBytes(Paths.get(templatePath)));
            ((StringTemplateLoader) freemarkerConfig.getTemplateLoader()).putTemplate(templateName, templateContent);
            return freemarkerConfig.getTemplate(templateName);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public String processTemplate(String templatePath,String templateName, Map<String, Object> data) {
       // Template template = loadTemplate(templateName, TEMPLATE_DIRECTORY + templateName + ".ftl");
        Template template = loadTemplate(templateName, templatePath + templateName + ".ftl");
        try (StringWriter writer = new StringWriter()) {
            template.process(data, writer);
            return writer.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
    public String processTemplate(String templateName, Map<String, Object> data) {
         Template template = loadTemplate(templateName, TEMPLATE_DIRECTORY + templateName + ".ftl");
        //Template template = loadTemplate(templateName, templatePath + templateName + ".ftl");
        try (StringWriter writer = new StringWriter()) {
            template.process(data, writer);
            return writer.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}

