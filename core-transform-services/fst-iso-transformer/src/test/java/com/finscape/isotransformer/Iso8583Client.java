package com.finscape.isotransformer;

import org.jpos.iso.ISOException;
import org.jpos.iso.ISOMsg;
import org.jpos.iso.packager.GenericPackager;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
/**
 * @author Naresh
 */
public class Iso8583Client {

    public static void mainnn(String[] args) {
        String serverHost = "10.253.2.44";
        int serverPort = 14500;

        try {
            // Load ISO 8583 message packager
            GenericPackager packager = new GenericPackager("E:\\WS_API_Manager\\baseapimanager\\iso-server\\src\\main\\resources\\iso93ascii.xml");
            // Create socket connection
            Socket socket = new Socket(serverHost, serverPort);
            System.out.println("Connected to server");

            // Create ISO message
            ISOMsg isoMsg = createIsoMessage(packager);

            // Print the unpacked ISO8583 message
            System.out.println("Message to send:");
            isoMsg.dump(System.out, "");

            // Pack the ISO message
            byte[] isoMsgBytes = isoMsg.pack();

            // Send the ISO message
            OutputStream outputStream = socket.getOutputStream();
            outputStream.write(isoMsgBytes);
            System.out.println("Sent message to server");

            // Receive response from server
            InputStream inputStream = socket.getInputStream();
            byte[] responseBuffer = new byte[4096];
            int bytesRead = inputStream.read(responseBuffer);

            if (bytesRead > 0) {
                byte[] responseData = new byte[bytesRead];
                System.arraycopy(responseBuffer, 0, responseData, 0, bytesRead);
                ISOMsg responseIsoMsg = new ISOMsg();
                responseIsoMsg.setPackager(packager);
                responseIsoMsg.unpack(responseData);

                // Print response message
                System.out.println("Response from server:");
                responseIsoMsg.dump(System.out, "");
            }

            // Close resources
            inputStream.close();
            outputStream.close();
            socket.close();
        } catch (IOException  e) {
            e.printStackTrace();
        }
        catch (  ISOException e) {
            e.printStackTrace();
        }
    }

    private static ISOMsg createIsoMessage(GenericPackager packager) throws ISOException {
        ISOMsg isoMsg = new ISOMsg();
        isoMsg.setPackager(packager);
        // Example ISO 8583 fields
        isoMsg.setMTI("0200");
        isoMsg.set(3, "000000");
        isoMsg.set(4, "100.00");
        isoMsg.set(11, "000001");
        isoMsg.set(41, "12345678");
        isoMsg.set(42, "87654321");

        return isoMsg;
    }
}
