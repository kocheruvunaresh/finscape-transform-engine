package com.finscape.isotransformer.services;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.jpos.iso.BaseChannel;
import org.jpos.iso.IF_CHAR;
import org.jpos.iso.ISOBasePackager;
import org.jpos.iso.ISOException;
import org.jpos.iso.ISOFieldPackager;
import org.jpos.iso.ISOMsg;
import org.jpos.iso.ISOPackager;
import org.jpos.iso.ISORequestListener;
import org.jpos.iso.ISOServer;
import org.jpos.iso.ISOSource;
import org.jpos.iso.ServerChannel;
import org.jpos.iso.channel.ASCIIChannel;
import org.jpos.iso.packager.GenericPackager;

public class IsoServer implements ISORequestListener {

	
	  /**
     * @param args the command line arguments
     */
    public static void main(String[] args) throws ISOException {
        String hostname = "localhost";
        int portNumber = 9999;
 
        // membuat sebuah packager
        ISOPackager packager = new GenericPackager("iso93ascii.xml");
        ISOFieldPackager f11 = new IF_CHAR(12,"STAN");
        f11.setPad(true);
        ((ISOBasePackager) packager).setFieldPackager(11,f11);
        
        // membuat channel
        ServerChannel channel = new ASCIIChannel(hostname, portNumber, packager);
        // membuat server
        ISOServer server = new ISOServer(portNumber, channel,null);
        server.addISORequestListener(new IsoServer());
 
        new Thread(server).start();
 
        System.out.println("Server listening @ [" + portNumber+"]");
    }
 
    public boolean process(ISOSource isoSrc, ISOMsg isoMsg) {
        try {
            System.out.println("Request listening @ ["+((BaseChannel)isoSrc).getSocket().getInetAddress().getHostAddress()+"]");
            if (isoMsg.getMTI().equalsIgnoreCase("1800")) {
                    acceptNetworkMsg(isoSrc, isoMsg);
            } else if(isoMsg.getMTI().equalsIgnoreCase("1200")) {
            	acceptTransaction(isoSrc,isoMsg);
            }
        } catch (IOException ex) {
            Logger.getLogger(IsoServer.class.getName()).log(Level.SEVERE, null, ex);
        } catch (ISOException ex) {
            Logger.getLogger(IsoServer.class.getName()).log(Level.SEVERE, null, ex);
        }
        return false;
    }
 
    private void acceptTransaction(ISOSource isoSrc, ISOMsg isoMsg) throws ISOException,IOException {

    	System.out.println("Accepting Transaction Request");
    	 ISOPackager packager = new GenericPackager("iso93ascii.xml");
         ISOFieldPackager f11 = new IF_CHAR(12,"STAN");
         f11.setPad(true);
         ((ISOBasePackager) packager).setFieldPackager(11,f11);
         
        ISOMsg reply = new ISOMsg();
        reply.setPackager(packager);
        reply.setMTI("1210");
        reply.set(2, "0001021250919601");
        reply.set(3, "310000");
        reply.set(11, "9757061");
        reply.set(12, "20251205173649");
        reply.set(17, "20251205");
        reply.set(32, "000005");
        reply.set(37, "9757061");
        reply.set(38, "UNI000");
        reply.set(39, "114");
        reply.set(41, "0000000000000005");
        reply.set(48, "+0000000000000000+0000000000000000+0000000000000000+0000000000000000+0000000000000000");
        reply.set(49, "NZD");
        reply.set(123, "MBK");
        reply.set(125, "<ACCOUNTS><ACCOUNT><AccountNumber>0317980006616011</AccountNumber><AccountType>CAA</AccountType><AccountStatus>A</AccountStatus><CustomerId>A460610</CustomerId><Currency>NZD</Currency><BranchCode>17980</BranchCode><OpeningDate>21-FEB-12</OpeningDate><AvailableBalance>6.63</AvailableBalance><LedgerBalance>6.63</LedgerBalance><BranchName>AUCKLAND</BranchName><InterestRate>0</InterestRate></ACCOUNT><ACCOUNT><AccountNumber>0317980226598001</AccountNumber><AccountType>SBA</AccountType><AccountStatus>D</AccountStatus><CustomerId>A460610</CustomerId><Currency>USD</Currency><BranchCode>17980</BranchCode><OpeningDate>11-JUN-18</OpeningDate><AvailableBalance>0</AvailableBalance><LedgerBalance>0</LedgerBalance><BranchName>AUCKLAND</BranchName><InterestRate>0</InterestRate></ACCOUNT><ACCOUNT><AccountNumber>0317980230036001</AccountNumber><AccountType>SBA</AccountType><AccountStatus>A</AccountStatus><CustomerId>A460610</CustomerId><Currency>NZD</Currency><BranchCode>17980</BranchCode><OpeningDate>");
        reply.set(126, "16-AUG-18</OpeningDate><AvailableBalance>0</AvailableBalance><LedgerBalance>0</LedgerBalance><BranchName>AUCKLAND</BranchName><InterestRate>0</InterestRate></ACCOUNT></ACCOUNTS>");
 
        isoSrc.send(reply);
		
	}

	private void acceptNetworkMsg(ISOSource isoSrc, ISOMsg isoMsg) throws ISOException, IOException {
        System.out.println("Accepting Network Management Request");
        ISOMsg reply = (ISOMsg) isoMsg.clone();
        reply.setMTI("1810");
        reply.set(39, "00");
        reply.set(125, "<ACCOUNTS><ACCOUNT><AccountNumber>0317980006616011</AccountNumber><AccountType>CAA</AccountType><AccountStatus>A</AccountStatus><CustomerId>A460610</CustomerId><Currency>NZD</Currency><BranchCode>17980</BranchCode><OpeningDate>21-FEB-12</OpeningDate><AvailableBalance>6.63</AvailableBalance><LedgerBalance>6.63</LedgerBalance><BranchName>AUCKLAND</BranchName><InterestRate>0</InterestRate></ACCOUNT><ACCOUNT><AccountNumber>0317980226598001</AccountNumber><AccountType>SBA</AccountType><AccountStatus>D</AccountStatus><CustomerId>A460610</CustomerId><Currency>USD</Currency><BranchCode>17980</BranchCode><OpeningDate>11-JUN-18</OpeningDate><AvailableBalance>0</AvailableBalance><LedgerBalance>0</LedgerBalance><BranchName>AUCKLAND</BranchName><InterestRate>0</InterestRate></ACCOUNT><ACCOUNT><AccountNumber>0317980230036001</AccountNumber><AccountType>SBA</AccountType><AccountStatus>A</AccountStatus><CustomerId>A460610</CustomerId><Currency>NZD</Currency><BranchCode>17980</BranchCode><OpeningDate>");
        reply.set(126, "16-AUG-18</OpeningDate><AvailableBalance>0</AvailableBalance><LedgerBalance>0</LedgerBalance><BranchName>AUCKLAND</BranchName><InterestRate>0</InterestRate></ACCOUNT></ACCOUNTS>");
 
        isoSrc.send(reply);
    }
}
