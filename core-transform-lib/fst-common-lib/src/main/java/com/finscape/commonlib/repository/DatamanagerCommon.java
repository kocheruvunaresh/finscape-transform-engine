package com.finscape.commonlib.repository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import org.json.simple.JSONObject;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.simple.SimpleJdbcCall;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.stereotype.Component;

import com.finscape.commonlib.dto.ServiceDefinitionDTO;
import com.finscape.commonlib.exception.CustomDatabaseAdapterException;
import com.finscape.commonlib.model.AuditTrail;

@Component
public class DatamanagerCommon {

    private static Statement statement;
    private static ResultSet resultSet;
    
    private static final Logger logger = LoggerFactory.getLogger( DatamanagerCommon.class );

	public List<Map<String, String>> getListByQuery(String queryString, ServiceDefinitionDTO service, AuditTrail audit)
			throws CustomDatabaseAdapterException {
		long start = System.nanoTime();
        Connection conn = null;
        List<Map<String, String>> mapList = null;
        try {
            audit.setUrl("DBName:"+service.getDatabaseUrl()+", userId:"+service.getDatabaseUserName( ));

            Class.forName(service.getDatabaseDriverName());
            conn = DriverManager.getConnection(service.getDatabaseUrl(), service.getDatabaseUserName(), service.getDbPassword());
            if (conn != null) {
            	
                audit.setDestinationRequestDate( new Date() );
                logger.debug("Connected to the database");
                statement = conn.createStatement();
                resultSet = statement.executeQuery(queryString);
                mapList = getList(resultSet);
                audit.setDestinationResponseDate( new Date() );
            }
        } catch (ClassNotFoundException ex) {
            logger.info("Could not find database driver class");
            ex.printStackTrace();
            throw new CustomDatabaseAdapterException("Could not find database driver class");
        } catch (SQLException ex) {
            if (ex.getMessage().contains(" does not exist")) {
            	logger.info("An error occurred. Maybe Table not exist");
                throw new CustomDatabaseAdapterException("An error occurred. Maybe Table not exist");
            } else if (ex.getMessage().contains(" syntax error at or near")) {
            	logger.info("An error occurred. Query syntex is wrong");
                throw new CustomDatabaseAdapterException("An error occurred. Query syntex is wrong");
            }
            logger.info("An error occurred. Maybe user/password is invalid");
            ex.printStackTrace();
            throw new CustomDatabaseAdapterException("An error occurred. Maybe user/password is invalid");
        } finally {
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }
        }
        long end = System.nanoTime();
        long serviceTime = TimeUnit.NANOSECONDS.toMillis( end - start );
        audit.setServiceTime( serviceTime );

        logger.info( "Execution  took = {} ms", serviceTime );
        return mapList;
    
	}

    public List<Map<String, String>> getList(ResultSet resultSet) throws SQLException {
        List<Map<String, String>> mapList = new ArrayList<>();
        ResultSetMetaData resultSetMetaData = resultSet.getMetaData();
        int columnNumber = resultSetMetaData.getColumnCount();
        while (resultSet.next()) {
            Map<String, String> map = new HashMap<>();
            int count = 1;
            while (count <= columnNumber) {
                String columnName = resultSetMetaData.getColumnName(count);
                map.put(columnName, resultSet.getString(columnName));
                count++;
            }
            mapList.add(map);
        }
        return mapList;
    }
    
	public List<Map<String, String>> insertQuery(String queryString, ServiceDefinitionDTO service, String perationType, AuditTrail audit)
			throws CustomDatabaseAdapterException {

        Connection conn = null;
        List<Map<String, String>> mapList =  new ArrayList<>();
        try {
            audit.setUrl("DBName:"+service.getDatabaseUrl()+", userId:"+service.getDatabaseUserName( ));

            Class.forName(service.getDatabaseDriverName());
            conn = DriverManager.getConnection(service.getDatabaseUrl(), service.getDatabaseUserName(), service.getDbPassword());
            if (conn != null) {                
            	audit.setDestinationRequestDate( new Date() );

            	logger.info("Connected to the database");
            	statement = conn.createStatement();
                if("select".equalsIgnoreCase(perationType)) {
                    resultSet = statement.executeQuery(queryString);
                    mapList = getList(resultSet);
                }
				if ("insert".equalsIgnoreCase(perationType)) {

					try {
						statement.executeUpdate(queryString);
						Map<String, String> map = new HashMap<>();
						map.put("insertstatus", "1");
						mapList.add(map);
					} catch (SQLException e) {
						Map<String, String> map = new HashMap<>();
						map.put("insertstatus", "0");
						mapList.add(map);
						e.printStackTrace();
					}
					audit.setDestinationResponseDate(new Date());
				}
            }
        } catch (ClassNotFoundException ex) {
        	logger.info("Could not find database driver class");
            ex.printStackTrace();
            throw new CustomDatabaseAdapterException("Could not find database driver class");
        } catch (SQLException ex) {
            if (ex.getMessage().contains(" does not exist")) {
            	logger.info("An error occurred. Maybe Table not exist");
                throw new CustomDatabaseAdapterException("An error occurred. Maybe Table not exist");
            } else if (ex.getMessage().contains(" syntax error at or near")) {
            	logger.info("An error occurred. Query syntex is wrong");
                throw new CustomDatabaseAdapterException("An error occurred. Query syntex is wrong");
            }
            logger.info("An error occurred. Maybe user/password is invalid");
            ex.printStackTrace();
            throw new CustomDatabaseAdapterException("An error occurred. Maybe user/password is invalid");
        } finally {
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }
        }
        return mapList;
	}
	
	public List<Map<String, String>> deleteQuery(String queryString, ServiceDefinitionDTO service, AuditTrail audit)
			throws CustomDatabaseAdapterException {

        Connection conn = null;
        List<Map<String, String>> mapList = new ArrayList<>();
        try {
            Class.forName(service.getDatabaseDriverName());
            conn = DriverManager.getConnection(service.getDatabaseUrl(), service.getDatabaseUserName(), service.getDbPassword());
            if (conn != null) {
            	
                audit.setDestinationRequestDate( new Date() );
                logger.info("Connected to the database");
                statement = conn.createStatement();
                int cnt = statement.executeUpdate(queryString);
                if(cnt>0) {
                	Map<String, String> map = new HashMap<>();
					map.put("status", "Data deleted succsessfully..!");
					mapList.add(map);
                } else {
                	Map<String, String> map = new HashMap<>();
					map.put("status", "Please give valid data for deleting..!");
					mapList.add(map);
                }
                audit.setDestinationResponseDate( new Date() );
            }
        } catch (ClassNotFoundException ex) {
            logger.info("Could not find database driver class");
            ex.printStackTrace();
            throw new CustomDatabaseAdapterException("Could not find database driver class");
        } catch (SQLException ex) {
            if (ex.getMessage().contains(" does not exist")) {
                logger.info("An error occurred. Maybe Table not exist");
                throw new CustomDatabaseAdapterException("An error occurred. Maybe Table not exist");
            } else if (ex.getMessage().contains(" syntax error at or near")) {
                logger.info("An error occurred. Query syntex is wrong");
                throw new CustomDatabaseAdapterException("An error occurred. Query syntex is wrong");
            }
            logger.info("An error occurred. Maybe user/password is invalid");
            ex.printStackTrace();
            throw new CustomDatabaseAdapterException("An error occurred. Maybe user/password is invalid");
        } finally {
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }
        }
        return mapList;
	}
	
    @SuppressWarnings( "unchecked" )
    public List< Map< String, String > > executeStoredProcedure( JSONObject payload, ServiceDefinitionDTO service, AuditTrail audit ) throws CustomDatabaseAdapterException
    {
        List< Map< String, String > > mapList = new ArrayList<>();
        Map< String, String > map = new HashMap<>();
        try
        {
           // String procedureName = payload.get(service.getQuery()).toString();
            DriverManagerDataSource datasource = new DriverManagerDataSource();
            datasource.setDriverClassName( service.getDatabaseDriverName() );
            datasource.setUrl( service.getDatabaseUrl() );
            datasource.setUsername( service.getDatabaseUserName() );
            datasource.setPassword( service.getDbPassword() );
            
            SimpleJdbcCall simpleJdbcCall = new SimpleJdbcCall( datasource );
            simpleJdbcCall.withProcedureName( service.getQuery() );
            
            JSONObject parameters = ( JSONObject ) payload.get( "parameters" );
            if( null != parameters )
            {
                MapSqlParameterSource params = new MapSqlParameterSource();
                Set<String> keySet = parameters.keySet();
                for ( String key : keySet )
                {
                    params.addValue(key, parameters.get(key));
                }
                
                logger.debug( "{}", "Connected to the database" );
                audit.setDestinationRequest(params.toString());
                audit.setDestinationRequestDate(new Date());
                logger.info("DestinationRequest = {}", params);
                Map< String, Object > data = simpleJdbcCall.execute(params);
                if( data != null && !data.isEmpty() )
                {
                    for ( Map.Entry< String, Object > entry : data.entrySet() )
                    {
                        map.put( entry.getKey(), entry.getValue() != null ? String.valueOf( entry.getValue() ) : null );
                    }
                }
                map.put( "status", "success" );
            }
            else
            {
                map.put( "status", "Invalid Parameters" );
            }
        }
        catch ( Exception ex )
        {
            map.put( "status", ex.getMessage() );
            /*if ( ex instanceof ClassNotFoundException )
            {
                logger.error( "{}", "Could not find database driver class" );
                ex.printStackTrace();
                throw new CustomDatabaseAdapterException( "Could not find database driver class" );
            }
            else if ( ex instanceof SQLException )
            {
                if ( ex.getMessage().contains( " does not exist" ) )
                {
                    logger.error( "{}", "An error occurred. Maybe Table not exist" );
                    throw new CustomDatabaseAdapterException( "An error occurred. Maybe Table not exist" );
                }
                else if ( ex.getMessage().contains( " syntax error at or near" ) )
                {
                    logger.error( "{}", "An error occurred. Query syntex is wrong" );
                    throw new CustomDatabaseAdapterException( "An error occurred. Query syntex is wrong" );
                }
                logger.error( "{}", "An error occurred. Maybe user/password is invalid" );
                ex.printStackTrace();
                throw new CustomDatabaseAdapterException( "An error occurred. Maybe user/password is invalid" );
            }
            else
            {
                logger.error( "{}", "An error occurred." );
                ex.printStackTrace();
                throw new CustomDatabaseAdapterException( "An error occurred. Failed to execute Stored Procedure" );
            }*/
        }
        
        mapList.add( map );
        return mapList;
    }
	
}
