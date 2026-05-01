package com.finscape.jsontransformer.util;

import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;

import org.jpos.iso.ISOException;
import org.jpos.iso.ISOMsg;
import org.jpos.iso.packager.GenericPackager;
 
public class ProcessISOMessage {
 
    public static void mainz(String[] args) throws ISOException {
        // Load package from resources directory.
    	ProcessISOMessage iSOMessage=new ProcessISOMessage();
        String isoMessage = "1800823001000000000000000000000000001011140319000001181011140319801";
    	iSOMessage.unpackISOMessage(isoMessage);
    	iSOMessage.packISOMessage();
    }

    public String unpackISOMessage(String isoMessage) throws ISOException {
        // Load package from resources directory.
        InputStream is = getClass().getResourceAsStream("/iso93ascii.xml");
        GenericPackager packager = new GenericPackager(is);
 
        // Setting packager
        ISOMsg isoMsg = new ISOMsg();
        isoMsg.setPackager(packager);
 
        // first, we must convert ISO8583 Message String to byte[]
        byte[] bIsoMessage = new byte[isoMessage.length()];
        for (int i = 0; i < bIsoMessage.length; i++) {
            bIsoMessage[i] = (byte) (int) isoMessage.charAt(i);
        }
 
        // second, we unpack the message
        isoMsg.unpack(bIsoMessage);     
 
        // last, print the unpacked ISO8583
        System.out.println("MTI='"+isoMsg.getMTI()+"'");
        for(int i=1; i<=isoMsg.getMaxField(); i++){
            if(isoMsg.hasField(i))
                System.out.println(i+"='"+isoMsg.getString(i)+"'");
        }
       return null;
    }
    

    public ISOMsg packISOMessage() throws ISOException {
    	 // Initialize packager. in this example, I'm using
        // XML packager. We also can use Java Code Packager
        // This code throws ISOException
    	InputStream is = getClass().getResourceAsStream("/iso93ascii.xml");
        GenericPackager packager = new GenericPackager(is);
        
        // Setting packager
        ISOMsg isoMsg = new ISOMsg();
        isoMsg.setPackager(packager);
 
        isoMsg.set(0, "0800");
        isoMsg.set(7, (new SimpleDateFormat("MMddHHmmss")).format(new Date()));
        isoMsg.set(11, "990019");
        isoMsg.set(12, (new SimpleDateFormat("HHmmss")).format(new Date()));
        isoMsg.set(13, (new SimpleDateFormat("MMdd")).format(new Date()));
        isoMsg.set(70, "001");
 
        // pack the ISO 8583 Message
        byte[] bIsoMsg = isoMsg.pack();
 
        // output ISO 8583 Message String
        String isoMessage = "";
        for (int i = 0; i < bIsoMsg.length; i++) {
            isoMessage += (char) bIsoMsg[i];
        }
        System.out.println("Packed ISO8385 Message = '"+isoMessage+"'");
        
        return isoMsg;
        
    }
 
}

