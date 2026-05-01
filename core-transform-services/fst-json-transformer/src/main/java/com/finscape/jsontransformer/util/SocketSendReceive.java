package com.finscape.jsontransformer.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketException;
import java.util.Date;

public class SocketSendReceive {
	
	private Socket clientSocket;
	private PrintWriter out;
	private BufferedReader in;

	public void startConnection(String ip,int port) {
		try {
			this.clientSocket = new Socket();
			this.clientSocket.connect(new InetSocketAddress(ip, port));
			this.out = new PrintWriter(clientSocket.getOutputStream(), true);
			this.in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	public String sendMessage(String req) {
		try {
			try {
				String line = this.in.readLine();
	            while (line != null) {
	               if (line.contains("exit")) {
	            	   line = null;
	               } else {
	            	   line = in.readLine();
	               }
	            }
	            System.out.println("Request sent at :: " + new Date());
	            this.out.println(req);
	            this.out.flush();
	            line = this.in.readLine();
	            return line;
			} catch (SocketException e) {
				stopConnection();
				e.printStackTrace();
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
		return null;
	}

	public void stopConnection() {
		try {
			this.in.close();
			this.out.close();
			this.clientSocket.close();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	String sendReceiveData(String value,String ip,int port) {
		String response ="";
		startConnection(ip,port);
		if (this.clientSocket != null && this.out != null  && this.in != null) {
			 response = sendMessage(value);
			System.out.println(response);
			System.out.println("Request received at :: " + new Date());
			stopConnection();
		}
		return response;
	}


}
