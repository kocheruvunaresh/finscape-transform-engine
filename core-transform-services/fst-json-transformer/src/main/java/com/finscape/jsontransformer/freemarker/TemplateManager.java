
package com.finscape.jsontransformer.freemarker;

import java.io.File;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Map;

import org.apache.commons.io.FilenameUtils;

import freemarker.cache.StringTemplateLoader;
import freemarker.ext.beans.BeansWrapperBuilder;
import freemarker.template.Configuration;
import freemarker.template.Template;

public class TemplateManager
{
    private Configuration freemarkerConfig;
    
    private String templateDirectory;
    
    public TemplateManager()
    {
        freemarkerConfig = new Configuration( Configuration.VERSION_2_3_23 );
        freemarkerConfig.setTagSyntax( Configuration.ANGLE_BRACKET_TAG_SYNTAX );
        freemarkerConfig.setDefaultEncoding( "UTF-8" );
        freemarkerConfig.setNumberFormat( "computer" );
        freemarkerConfig.setObjectWrapper( new BeansWrapperBuilder( Configuration.VERSION_2_3_23 ).build() );
        freemarkerConfig.setTemplateLoader( new StringTemplateLoader() );
    }

    private Template loadTemplate( String templateName, String templatePath )
    {
        try
        {
            String templateContent = new String( Files.readAllBytes( Paths.get( templatePath ) ) );
            ( ( StringTemplateLoader ) freemarkerConfig.getTemplateLoader() ).putTemplate( templateName, templateContent );
            return freemarkerConfig.getTemplate( templateName );
        }
        catch ( IOException e )
        {
            throw new RuntimeException( e );
        }
    }

    public String processTemplate( String templateName, Map< String, Object > data, String templateDirectory  )
    {
        if( templateName != null && templateName.endsWith( ".ftl" ) )
            templateName = FilenameUtils.getBaseName( templateName ).trim();
        
        Template template = loadTemplate( templateName, templateDirectory + File.separator + templateName + ".ftl" );
        try (StringWriter writer = new StringWriter())
        {
            template.process( data, writer );
            return writer.toString();
        }
        catch ( Exception e )
        {
            throw new RuntimeException( e );
        }
    }

    public String getTemplateDirectory()
    {
        return templateDirectory;
    }

    public void setTemplateDirectory( String templateDirectory )
    {
        this.templateDirectory = templateDirectory;
    }
}
