package com.finscape.isotransformer.services;

import java.io.InputStream;
import java.net.ServerSocket;
import java.net.Socket;

import jakarta.annotation.PostConstruct;

import org.jpos.iso.ISOMsg;
import org.jpos.iso.ISOUtil;
import org.jpos.iso.packager.GenericPackager;
import org.springframework.stereotype.Service;

/**
 * @author Naresh
 */
@Service
public class Iso8583ListenerService {

    private static final int PORT = 9999;

    @PostConstruct
    public void startServer() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                ServerSocket serverSocket = null;
                try {
                    serverSocket = new ServerSocket(PORT);
                    System.out.println("ISO 8583 listener started on port " + PORT);

                    while (true) {
                        Socket socket = null;
                        try {
                            socket = serverSocket.accept();
                            handleClient(socket);
                        } catch (Exception e) {
                            e.printStackTrace();
                            if (socket != null) {
                                try {
                                    socket.close();
                                } catch (Exception ex) {
                                    ex.printStackTrace();
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    if (serverSocket != null) {
                        try {
                            serverSocket.close();
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }
            }
        }).start();
    }

    private void handleClient(Socket socket) {
        InputStream inputStream = null;
        try {
            inputStream = socket.getInputStream();
            byte[] buffer = new byte[4096];
            int bytesRead = inputStream.read(buffer);

            System.out.println("RECEIVED:" + ISOUtil.byte2hex(buffer));
            System.out.println("HEX:" + ISOUtil.hexString(buffer));
            System.out.println("DUMP:" + ISOUtil.dumpString(buffer));
            if (bytesRead > 0) {
                ISOMsg isoMsg = parseIsoMessage(buffer, bytesRead);
                processIsoMessage(isoMsg, socket);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            if (socket != null) {
                try {
                    socket.close();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    private ISOMsg parseIsoMessage(byte[] message, int length) throws Exception {
        ISOMsg isoMsg = new ISOMsg();
		InputStream is = getClass().getResourceAsStream("/iso93ascii.xml");
        //String packagerPath = "E:\\ISO8583\\Iso_Listiner_Jpos\\src\\main\\resources\\iso93ascii.xml";
        GenericPackager packager = new GenericPackager(is);
        isoMsg.setPackager(packager);
        isoMsg.unpack(message);
        return isoMsg;
    }

    private void processIsoMessage(ISOMsg isoMsg, Socket socket) {
        try {
            System.out.println("Received message with MTI: " + isoMsg.getMTI());
            switch (isoMsg.getMTI()) {
                case "0200":
                    // Process financial request (MTI 0200)
                    sendFinancialResponse(socket, isoMsg);
                    break;
                case "0400":
                    // Process reversal request (MTI 0400)
                    sendReversalResponse(socket, isoMsg);
                    break;
                default:
                    // Handle unknown MTI or other cases
                    sendDefaultResponse(socket, isoMsg);
                    break;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void sendFinancialResponse(Socket socket, ISOMsg request) {
        try {
            ISOMsg response = buildFinancialResponse(request);
            sendResponse(socket, response);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void sendReversalResponse(Socket socket, ISOMsg request) {
        try {
            ISOMsg response = buildReversalResponse(request);
            sendResponse(socket, response);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void sendDefaultResponse(Socket socket, ISOMsg request) {
        try {
            ISOMsg response = buildDefaultResponse(request);
            sendResponse(socket, response);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private ISOMsg buildFinancialResponse(ISOMsg request) throws Exception {
        ISOMsg response = (ISOMsg) request.clone();
        response.setMTI("0210");
        response.set(39, "00");
        return response;
    }

    private ISOMsg buildReversalResponse(ISOMsg request) throws Exception {
        ISOMsg response = (ISOMsg) request.clone();
        response.setMTI("0410");
        response.set(39, "00");
        return response;
    }

    private ISOMsg buildDefaultResponse(ISOMsg request) throws Exception {
        ISOMsg response = (ISOMsg) request.clone();
        response.setMTI("0510");
        response.set(39, "12");
        return response;
    }

    private void sendResponse(Socket socket, ISOMsg response) throws Exception {
        socket.getOutputStream().write(response.pack());
        System.out.println("Sent response with MTI: " + response.getMTI());
    }
}
