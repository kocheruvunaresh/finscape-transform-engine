package com.finscape.jsontransformer.util;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Date;

import org.jpos.iso.IF_CHAR;
import org.jpos.iso.ISOException;
import org.jpos.iso.ISOFieldPackager;
import org.jpos.iso.ISOMsg;
import org.jpos.iso.ISOPackager;
import org.jpos.iso.channel.ASCIIChannel;
import org.jpos.iso.packager.GenericPackager;
import org.jpos.util.LogListener;
import org.jpos.util.LogSource;
import org.jpos.util.SimpleLogListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import com.finscape.commonlib.dto.ServiceDefinitionDTO;

import lombok.extern.log4j.Log4j2;

@Component
@Log4j2
public class PostilionMessager {

	private org.jpos.util.Logger isoLogger;
	private GenericPackager packager;
	private ASCIIChannel channel;
	
    private final Environment env;
    	
	@Autowired
	public PostilionMessager(Environment env) {
        this.env = env;
        initialize();
	}

	private void initialize() {
		try {
			isoLogger = new org.jpos.util.Logger();
			isoLogger.addListener((LogListener) new SimpleLogListener(System.out));
			String filePath = env.getProperty("templateFilePath")+File.separator+ "iso93ascii.xml";
			InputStream is = Files.newInputStream(Paths.get(filePath));
			packager = new GenericPackager(is);
			ISOFieldPackager f11 = new IF_CHAR(12,"STAN");
			f11.setPad(true);
			packager.setFieldPackager(11,f11);
			
		} catch (Exception e) {
			log.error("Unable to create the iso message packer", e);
			e.printStackTrace();
		}
	}

	public void Connect(ServiceDefinitionDTO isoMapping ) {
		try {

			if (channel == null) {
				channel = new ASCIIChannel(isoMapping.getIsoHostName(), Integer.parseInt(isoMapping.getIsoPortNo()), (ISOPackager) packager);
				channel.setTimeout(80000);
				((LogSource) channel).setLogger(isoLogger, isoMapping.getIsoChannelName());
				channel.setPackager(packager);
			}

			if (channel.isConnected()) {
				channel.disconnect();
			}

			channel.connect();
		} catch (Exception ex) {
			ex.printStackTrace();
		}
	}

	public void disconnect() {
		try {
			if (channel != null)
				channel.disconnect();
		} catch (Exception e) {
			e.printStackTrace();
			log.error("Channel disconnect failed", e);
		}
	}

	public boolean signOn(ServiceDefinitionDTO isoMapping ) throws Exception {
		boolean isSignedOn = false;
		
		if (channel == null) {
			Connect(isoMapping);
		} else if (!channel.isConnected()) {
			Connect(isoMapping);
		}
		ISOMsg sign = new ISOMsg();
        sign.setPackager(packager);
		sign.set(0, "0800");
		sign.set(7, (new SimpleDateFormat("MMddHHmmss")).format(new Date()));
		sign.set(11, (new SimpleDateFormat("HHmmss")).format(new Date()));
		sign.set(12, (new SimpleDateFormat("HHmmss")).format(new Date()));
		sign.set(13, (new SimpleDateFormat("MMdd")).format(new Date()));
		sign.set(70, "001");
		printISOMessage(sign);
		channel.send(sign);
		ISOMsg res = channel.receive();

		if (res.getMTI().equals("0810")) {
			isSignedOn = true;
		}
		return isSignedOn;
	}

	public ISOMsg sendMessage(ServiceDefinitionDTO isoMapping, ISOMsg msg) throws Exception {
		ISOMsg response = null;
		Connect(isoMapping);

		if (channel == null)
			throw new Exception("Channel is not connected.");

		try {
			
			channel.send(msg);
			response = channel.receive();
		} catch (Exception e) {
			e.printStackTrace();
			log.error("Unable to send message", e);
		}
		return response;
	}

	private void printISOMessage(ISOMsg isoMsg) {
		try {
			System.out.printf("MTI = %s%n", isoMsg.getMTI());
			for (int i = 1; i <= isoMsg.getMaxField(); i++) {
				if (isoMsg.hasField(i)) {
					System.out.printf("Field (%s) = %s%n", i, isoMsg.getString(i));
				}
			}
		} catch (ISOException e) {
			e.printStackTrace();
		}
	}
 }
