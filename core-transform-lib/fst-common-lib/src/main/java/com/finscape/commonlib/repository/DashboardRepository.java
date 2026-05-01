package com.finscape.commonlib.repository;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import com.finscape.commonlib.request.DashboardFilter;


@Repository
public class DashboardRepository {
	
	Logger logger = LoggerFactory.getLogger(DashboardRepository.class);
	
	@Autowired
	EntityManager entityManager;
	
	public List< Object[] > getOperationWiseMetrics(DashboardFilter dashboardFilter, String dbName){
		
		List< Object[] > results = new ArrayList<>();
		String queryString = "select a.operation_name as operation, \r\n" + 
				"sum(extract (second from a.source_response_date - a.source_request_date )) total,\r\n" + 
				"avg(extract (second from a.source_response_date - a.source_request_date )) avg,\r\n" + 
				"max(extract (second from a.source_response_date - a.source_request_date )) max,\r\n" + 
				"min(extract (second from a.source_response_date - a.source_request_date )) min,\r\n" + 
				"count(a.operation_name) as count\r\n" + 
				"from audittrail a \r\n" + 
				"where \r\n";
				if (dashboardFilter.getOperationId()==null || (dashboardFilter.getOperationId()!=null && dashboardFilter.getOperationId().equalsIgnoreCase("all")) || (dashboardFilter.getOperationId()!=null && dashboardFilter.getOperationId().length()==0)){
					queryString += " a.operationid is not null";
				} else if(dashboardFilter.getOperationId()!=null && dashboardFilter.getOperationId().length()>0) {
					queryString += " a.operationid = '"+dashboardFilter.getOperationId()+"'";
				}  
				
				queryString += " and ";
				if(dashboardFilter.getChannelName()==null || (dashboardFilter.getChannelName()!=null && dashboardFilter.getChannelName().equalsIgnoreCase("all")) || (dashboardFilter.getChannelName()!=null && dashboardFilter.getChannelName().length()==0)) {
					queryString += " (a.channel_name is null or a.channel_name is not null)";
			    } else if(dashboardFilter.getChannelName()!=null && dashboardFilter.getChannelName().length()>0) {
					queryString += " a.channel_name = '"+dashboardFilter.getChannelName()+"'";
				}  
				
				queryString += " and ";
				
				if(dashboardFilter.getFromDate()!=null && dashboardFilter.getFromDate().length()>0 && dashboardFilter.getToDate()!=null && dashboardFilter.getToDate().length()>0 ) {
					String fromDate=dashboardFilter.getFromDate();
					String toDate=dashboardFilter.getToDate();
					if(dbName.contains("oracle")) {
						try {
							SimpleDateFormat format1 = new SimpleDateFormat("MM-dd-yyyy");
							SimpleDateFormat format2 = new SimpleDateFormat("dd-MMM-yyyy");
							fromDate = format2.format(format1.parse(fromDate));
							toDate = format2.format(format1.parse(toDate));
						} catch (Exception e) {
							fromDate=dashboardFilter.getFromDate();
							toDate=dashboardFilter.getToDate();
						}
						queryString += " trunc(a.created_date) between '"+fromDate+"' AND '"+toDate+"' ";
					} else if(dbName.contains("postgresql")) {
						queryString += " a.created_date >= '"+fromDate+"' and a.created_date <= '"+toDate+"' ";
					} else {
						queryString += " a.created_date >= '"+fromDate+"' and a.created_date <= '"+toDate+"' ";
					}
				} else {
					switch (dashboardFilter.getDateRange()) {
					case "1":
						if(dbName.contains("oracle")) {
							queryString += "trunc(sysdate) - trunc(a.created_date) < 1";
						} else if(dbName.contains("postgresql")) {
							queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 1" ;
						} else {
							queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 1" ;
						}
						break;
					case "7":
						if(dbName.contains("oracle")) {
							queryString += "trunc(sysdate) - trunc(a.created_date) < 7";
						} else if(dbName.contains("postgresql")) {
							queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 7" ;
						} else {
							queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 7" ;
						}
						break;
					case "15":
						if(dbName.contains("oracle")) {
							queryString += "trunc(sysdate) - trunc(a.created_date) < 15";
						} else if(dbName.contains("postgresql")) {
							queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 15" ;
						} else {
							queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 15" ;
						}
						break;
					case "30":
						if(dbName.contains("oracle")) {
							queryString += "trunc(sysdate) - trunc(a.created_date) < 30";
						} else if(dbName.contains("postgresql")) {
							queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 30" ;
						} else {
							queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 30" ;
						}
						break;
					case "0":
						if(dbName.contains("oracle")) {
							queryString += "trunc(sysdate) = trunc(a.created_date) ";
						} else if(dbName.contains("postgresql")) {
							queryString += "date(a.created_date) = date(now())" ;
						} else {
							queryString += "date(a.created_date) = date(now())" ;
						}
						break;
					default:
						if(dbName.contains("oracle")) {
							queryString += "trunc(sysdate) - trunc(a.created_date) < 7";
						} else if(dbName.contains("postgresql")) {
							queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 7" ;
						} else {
							queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 7" ;
						}
						break;
					}
				}
				queryString += " group by a.operation_name ";
				
			//logger.info("Dashboard: Operation wise metrics :: "+queryString);
			
			Query query = entityManager.createNativeQuery(queryString).unwrap(org.hibernate.query.NativeQuery.class);
			results = query.getResultList();
			return results;
	}
	
	public List<Object[]> getAPIAccessCount(DashboardFilter dashboardFilter, String dbName) {
		List<Object[]> apiAccessCountRS = new ArrayList<Object[]>();
		
			String queryString = "select row_number() over(order by a.operation_name) rowNumber,count(a.operation_name ) count, a.operation_name operationName,";
			if(dbName.contains("oracle")) {
				queryString += "trunc (a.created_date) date1 from audittrail a where \r\n" ;
			} else if(dbName.contains("postgresql")) {
				queryString += "date(a.created_date) date1 from audittrail a where \r\n" ;
			} else {
				queryString += "date(a.created_date) date1 from audittrail a where \r\n" ;
			}
			if (dashboardFilter.getOperationId()==null || (dashboardFilter.getOperationId()!=null && dashboardFilter.getOperationId().equalsIgnoreCase("all")) || (dashboardFilter.getOperationId()!=null && dashboardFilter.getOperationId().length()==0)) {
				queryString += "a.operationid is not null";
			}else if(dashboardFilter.getOperationId()!=null && dashboardFilter.getOperationId().length()>0) {
				queryString += "a.operationid = '"+dashboardFilter.getOperationId()+"'";
			}  
			queryString += " and ";
			if(dashboardFilter.getChannelName()==null || (dashboardFilter.getChannelName()!=null && dashboardFilter.getChannelName().equalsIgnoreCase("all")) || (dashboardFilter.getChannelName()!=null && dashboardFilter.getChannelName().length()==0)) {
				queryString += "(a.channel_name is null or a.channel_name is not null)";
			}else if(dashboardFilter.getChannelName()!=null && dashboardFilter.getChannelName().length()>0) {
				queryString += "a.channel_name = '"+dashboardFilter.getChannelName()+"'";
			}
			queryString += " and ";
			
			if(dashboardFilter.getFromDate()!=null && dashboardFilter.getFromDate().length()>0 && dashboardFilter.getToDate()!=null && dashboardFilter.getToDate().length()>0 ) {
				String fromDate=dashboardFilter.getFromDate();
				String toDate=dashboardFilter.getToDate();
				if(dbName.contains("oracle")) {
					try {
						SimpleDateFormat format1 = new SimpleDateFormat("MM-dd-yyyy");
						SimpleDateFormat format2 = new SimpleDateFormat("dd-MMM-yyyy");
						fromDate = format2.format(format1.parse(fromDate));
						toDate = format2.format(format1.parse(toDate));
					} catch (Exception e) {
						fromDate=dashboardFilter.getFromDate();
						toDate=dashboardFilter.getToDate();
					}
					queryString += " trunc(a.created_date) between '"+fromDate+"' AND '"+toDate+"' ";
				} else if(dbName.contains("postgresql")) {
					queryString += " a.created_date >= '"+fromDate+"' and a.created_date <= '"+toDate+"' ";
				} else {
					queryString += " a.created_date >= '"+fromDate+"' and a.created_date <= '"+toDate+"' ";
				}
			} else {
			
				switch (dashboardFilter.getDateRange()) {
				
				case "1":
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) - trunc(a.created_date) < 1";
					} else if(dbName.contains("postgresql")) {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 1" ;
					} else {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 1" ;
					}
					break;
				case "7":
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) - trunc(a.created_date) < 7";
					} else if(dbName.contains("postgresql")) {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 7" ;
					} else {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 7" ;
					}
					break;
				case "15":
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) - trunc(a.created_date) < 15";
					} else if(dbName.contains("postgresql")) {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 15" ;
					} else {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 15" ;
					}
					break;
				case "30":
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) - trunc(a.created_date) < 30";
					} else if(dbName.contains("postgresql")) {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 30" ;
					} else {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 30" ;
					}
					break;
				case "0":
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) = trunc(a.created_date) ";
					} else if(dbName.contains("postgresql")) {
						queryString += "date(a.created_date) = date(now())" ;
					} else {
						queryString += "date(a.created_date) = date(now())" ;
					}
					break;
				default:
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) - trunc(a.created_date) < 30";
					} else if(dbName.contains("postgresql")) {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 30" ;
					} else {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 30" ;
					}
					break;
				}
			}
			if (dbName.contains("oracle")) {
				queryString += " group by a.operation_name, trunc(a.created_date ) ";
			} else if (dbName.contains("postgresql")) {
				queryString += " group by a.operation_name, date(a.created_date ) ";
			} else {
				queryString += " group by a.operation_name, date(a.created_date ) ";
			}

			Query query = entityManager.createNativeQuery(queryString).unwrap(org.hibernate.query.NativeQuery.class);
			
			apiAccessCountRS = query.getResultList();
			return apiAccessCountRS;
	}
	
	public List<Object[]> getAPISuccessCount(DashboardFilter dashboardFilter, String dbName) {
		List<Object[]> apiSuccessCountRSs = new ArrayList<Object[]>();
		
		String queryString = "select operation_name operationname, count(operation_name ) count from audittrail a where upper(status) like '%SUCCESS%' and ";
			if (dashboardFilter.getOperationId()==null 
					|| (dashboardFilter.getOperationId()!=null && dashboardFilter.getOperationId().equalsIgnoreCase("all")) ||
					(dashboardFilter.getOperationId()!=null && dashboardFilter.getOperationId().length()==0)){
				queryString += "a.operationid is not null";
			}else if(dashboardFilter.getOperationId()!=null && dashboardFilter.getOperationId().length()>0) {
				queryString += "a.operationid = '"+dashboardFilter.getOperationId()+"'";
			}  
			queryString += " and ";
			if(dashboardFilter.getChannelName()==null || 
						(dashboardFilter.getChannelName()!=null && dashboardFilter.getChannelName().equalsIgnoreCase("all")) ||
						(dashboardFilter.getChannelName()!=null && dashboardFilter.getChannelName().length()==0)) {
				queryString += "(a.channel_name is null or a.channel_name is not null)";
			}else if(dashboardFilter.getChannelName()!=null && dashboardFilter.getChannelName().length()>0) {
				queryString += "a.channel_name = '"+dashboardFilter.getChannelName()+"'";
			}
			queryString += " and ";
			
			if(dashboardFilter.getFromDate()!=null && dashboardFilter.getFromDate().length()>0 && dashboardFilter.getToDate()!=null && dashboardFilter.getToDate().length()>0 ) {
				String fromDate=dashboardFilter.getFromDate();
				String toDate=dashboardFilter.getToDate();
				if(dbName.contains("oracle")) {
					try {
						SimpleDateFormat format1 = new SimpleDateFormat("MM-dd-yyyy");
						SimpleDateFormat format2 = new SimpleDateFormat("dd-MMM-yyyy");
						fromDate = format2.format(format1.parse(fromDate));
						toDate = format2.format(format1.parse(toDate));
					} catch (Exception e) {
						fromDate=dashboardFilter.getFromDate();
						toDate=dashboardFilter.getToDate();
					}
					queryString += " trunc(a.created_date) between '"+fromDate+"' AND '"+toDate+"' ";
				} else if(dbName.contains("postgresql")) {
					queryString += " a.created_date >= '"+fromDate+"' and a.created_date <= '"+toDate+"' ";
				} else {
					queryString += " a.created_date >= '"+fromDate+"' and a.created_date <= '"+toDate+"' ";
				}
			} else {
				switch (dashboardFilter.getDateRange()) {
			
				case "1":
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) - trunc(a.created_date) < 1";
					} else if(dbName.contains("postgresql")) {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 1" ;
					} else {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 1" ;
					}
					break;
				case "7":
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) - trunc(a.created_date) < 7";
					} else if(dbName.contains("postgresql")) {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 7" ;
					} else {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 7" ;
					}
					break;
				case "15":
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) - trunc(a.created_date) < 15";
					} else if(dbName.contains("postgresql")) {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 15" ;
					} else {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 15" ;
					}
					break;
				case "30":
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) - trunc(a.created_date) < 30";
					} else if(dbName.contains("postgresql")) {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 30" ;
					} else {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 30" ;
					}
					break;
				case "0":
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) = trunc(a.created_date) ";
					} else if(dbName.contains("postgresql")) {
						queryString += "date(a.created_date) = date(now())" ;
					} else {
						queryString += "date(a.created_date) = date(now())" ;
					}
					break;
				default:
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) - trunc(a.created_date) < 30";
					} else if(dbName.contains("postgresql")) {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 30" ;
					} else {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 30" ;
					}
					break;
				}
			}
			queryString += " group by operation_name, status";
		
			//logger.info("Dashboard: API Success Count :: "+queryString);
			
			Query query = entityManager.createNativeQuery(queryString).unwrap(org.hibernate.query.NativeQuery.class);
			
			apiSuccessCountRSs = query.getResultList();
			return apiSuccessCountRSs;
	}
	
	public List<Object[]> getAPIFailureCount(DashboardFilter dashboardFilter, String dbName) {
		List<Object[]> apiFailureCountRSs = new ArrayList<Object[]>();
		
		String queryString = "select operation_name operationname, count(operation_name ) count from audittrail a where upper(status) not like '%SUCCESS%' and ";
			if (dashboardFilter.getOperationId()==null 
					|| (dashboardFilter.getOperationId()!=null && dashboardFilter.getOperationId().equalsIgnoreCase("all")) ||
					(dashboardFilter.getOperationId()!=null && dashboardFilter.getOperationId().length()==0)){
				queryString += "a.operationid is not null";
			}else if(dashboardFilter.getOperationId()!=null && dashboardFilter.getOperationId().length()>0) {
				queryString += "a.operationid = '"+dashboardFilter.getOperationId()+"'";
			}  
			queryString += " and ";
			if(dashboardFilter.getChannelName()==null || 
						(dashboardFilter.getChannelName()!=null && dashboardFilter.getChannelName().equalsIgnoreCase("all")) ||
						(dashboardFilter.getChannelName()!=null && dashboardFilter.getChannelName().length()==0)) {
				queryString += "(a.channel_name is null or a.channel_name is not null)";
			}else if(dashboardFilter.getChannelName()!=null && dashboardFilter.getChannelName().length()>0) {
				queryString += "a.channel_name = '"+dashboardFilter.getChannelName()+"'";
			}
			queryString += " and ";
			
			if(dashboardFilter.getFromDate()!=null && dashboardFilter.getFromDate().length()>0 && dashboardFilter.getToDate()!=null && dashboardFilter.getToDate().length()>0 ) {
				String fromDate=dashboardFilter.getFromDate();
				String toDate=dashboardFilter.getToDate();
				if(dbName.contains("oracle")) {
					try {
						SimpleDateFormat format1 = new SimpleDateFormat("MM-dd-yyyy");
						SimpleDateFormat format2 = new SimpleDateFormat("dd-MMM-yyyy");
						fromDate = format2.format(format1.parse(fromDate));
						toDate = format2.format(format1.parse(toDate));
					} catch (Exception e) {
						fromDate=dashboardFilter.getFromDate();
						toDate=dashboardFilter.getToDate();
					}
					queryString += " trunc(a.created_date) between '"+fromDate+"' AND '"+toDate+"' ";
				} else if(dbName.contains("postgresql")) {
					queryString += " a.created_date >= '"+fromDate+"' and a.created_date <= '"+toDate+"' ";
				} else {
					queryString += " a.created_date >= '"+fromDate+"' and a.created_date <= '"+toDate+"' ";
				}
			} else {
				switch (dashboardFilter.getDateRange()) {
			
				case "1":
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) - trunc(a.created_date) < 1";
					} else if(dbName.contains("postgresql")) {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 1" ;
					} else {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 1" ;
					}
					break;
				case "7":
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) - trunc(a.created_date) < 7";
					} else if(dbName.contains("postgresql")) {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 7" ;
					} else {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 7" ;
					}
					break;
				case "15":
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) - trunc(a.created_date) < 15";
					} else if(dbName.contains("postgresql")) {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 15" ;
					} else {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 15" ;
					}
					break;
				case "30":
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) - trunc(a.created_date) < 30";
					} else if(dbName.contains("postgresql")) {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 30" ;
					} else {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 30" ;
					}
					break;
				case "0":
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) = trunc(a.created_date) ";
					} else if(dbName.contains("postgresql")) {
						queryString += "date(a.created_date) = date(now())" ;
					} else {
						queryString += "date(a.created_date) = date(now())" ;
					}
					break;
				default:
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) - trunc(a.created_date) < 30";
					} else if(dbName.contains("postgresql")) {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 30" ;
					} else {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 30" ;
					}
					break;
				}	
			}
			queryString += " group by operation_name, status";
		
			logger.info("Dashboard: API Failure Count :: "+queryString);
			
			Query query = entityManager.createNativeQuery(queryString).unwrap(org.hibernate.query.NativeQuery.class);
			
			apiFailureCountRSs = query.getResultList();
			return apiFailureCountRSs;
	}
	
	public List<Object[]> getConnectorHitCount(DashboardFilter dashboardFilter, String dbName) {
		List<Object[]> connectorHitCountRSs = new ArrayList<Object[]>();
		
		String queryString = "select service_type connector, count(service_type) count from audittrail a where ";
		/*
		if (dashboardFilter.getOperationId()==null || (dashboardFilter.getOperationId()!=null && dashboardFilter.getOperationId().equalsIgnoreCase("all")) || (dashboardFilter.getOperationId()!=null && dashboardFilter.getOperationId().length()==0)){
			queryString += "a.operationid is not null";
		}else if(dashboardFilter.getOperationId()!=null && dashboardFilter.getOperationId().length()>0) {
			queryString += "a.operationid = '"+dashboardFilter.getOperationId()+"'";
		}  
		queryString += " and ";
	 	*/
		if(dashboardFilter.getChannelName()==null || 
					(dashboardFilter.getChannelName()!=null && dashboardFilter.getChannelName().equalsIgnoreCase("all")) ||
					(dashboardFilter.getChannelName()!=null && dashboardFilter.getChannelName().length()==0)) {
			queryString += "(a.channel_name is null or a.channel_name is not null)";
		}else if(dashboardFilter.getChannelName()!=null && dashboardFilter.getChannelName().length()>0) {
			queryString += "a.channel_name = '"+dashboardFilter.getChannelName()+"'";
		}
		queryString += " and ";
		
		if(dashboardFilter.getFromDate()!=null && dashboardFilter.getFromDate().length()>0 && dashboardFilter.getToDate()!=null && dashboardFilter.getToDate().length()>0 ) {
			String fromDate=dashboardFilter.getFromDate();
			String toDate=dashboardFilter.getToDate();
			if(dbName.contains("oracle")) {
				try {
					SimpleDateFormat format1 = new SimpleDateFormat("MM-dd-yyyy");
					SimpleDateFormat format2 = new SimpleDateFormat("dd-MMM-yyyy");
					fromDate = format2.format(format1.parse(fromDate));
					toDate = format2.format(format1.parse(toDate));
				} catch (Exception e) {
					fromDate=dashboardFilter.getFromDate();
					toDate=dashboardFilter.getToDate();
				}
				queryString += " trunc(a.created_date) between '"+fromDate+"' AND '"+toDate+"' ";
			} else if(dbName.contains("postgresql")) {
				queryString += " a.created_date >= '"+fromDate+"' and a.created_date <= '"+toDate+"' ";
			} else {
				queryString += " a.created_date >= '"+fromDate+"' and a.created_date <= '"+toDate+"' ";
			}
		} else {
			switch (dashboardFilter.getDateRange()) {
			case "1":
				if(dbName.contains("oracle")) {
					queryString += "trunc(sysdate) - trunc(a.created_date) < 1";
				} else if(dbName.contains("postgresql")) {
					queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 1" ;
				} else {
					queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 1" ;
				}
				break;
			case "7":
				if(dbName.contains("oracle")) {
					queryString += "trunc(sysdate) - trunc(a.created_date) < 7";
				} else if(dbName.contains("postgresql")) {
					queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 7" ;
				} else {
					queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 7" ;
				}
				break;
			case "15":
				if(dbName.contains("oracle")) {
					queryString += "trunc(sysdate) - trunc(a.created_date) < 15";
				} else if(dbName.contains("postgresql")) {
					queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 15" ;
				} else {
					queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 15" ;
				}
				break;
			case "30":
				if(dbName.contains("oracle")) {
					queryString += "trunc(sysdate) - trunc(a.created_date) < 30";
				} else if(dbName.contains("postgresql")) {
					queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 30" ;
				} else {
					queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 30" ;
				}
				break;
			case "0":
				if(dbName.contains("oracle")) {
					queryString += "trunc(sysdate) = trunc(a.created_date) ";
				} else if(dbName.contains("postgresql")) {
					queryString += "date(a.created_date) = date(now())" ;
				} else {
					queryString += "date(a.created_date) = date(now())" ;
				}
				break;
			default:
				if(dbName.contains("oracle")) {
					queryString += "trunc(sysdate) - trunc(a.created_date) < 30";
				} else if(dbName.contains("postgresql")) {
					queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 30" ;
				} else {
					queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 30" ;
				}
				break;
			}
		}
		queryString += " group by service_type";
	
		logger.info("Dashboard: Connector Hit Count :: "+queryString);
		
		Query query = entityManager.createNativeQuery(queryString).unwrap(org.hibernate.query.NativeQuery.class);
		
		connectorHitCountRSs = query.getResultList();
		return connectorHitCountRSs;
	}
	
	public List<Object[]> getThirdPartyAPIResponseMetrics(DashboardFilter dashboardFilter, String dbName){
			List<Object[]> results = new ArrayList<Object[]>();
			String queryString = "select a.operation_name Service, \r\n" + 
			"sum(extract (second from a.destination_response_date - a.destination_request_date )) total,\r\n" + 
			"avg(extract (second from a.destination_response_date - a.destination_request_date )) avg,\r\n" + 
			"max(extract (second from a.destination_response_date - a.destination_request_date )) max,\r\n" + 
			"min(extract (second from a.destination_response_date - a.destination_request_date )) min,\r\n" + 
			"count(a.operation_name) as count\r\n" +
			"from audittrail a where ";

			if (dashboardFilter.getOperationId()==null || (dashboardFilter.getOperationId()!=null && dashboardFilter.getOperationId().equalsIgnoreCase("all")) || (dashboardFilter.getOperationId()!=null && dashboardFilter.getOperationId().length()==0)){
				queryString += "a.operationid is not null";
			} else if(dashboardFilter.getOperationId()!=null && dashboardFilter.getOperationId().length()>0) {
				queryString += "a.operationid = '"+dashboardFilter.getOperationId()+"'";
			}  
			queryString += " and ";
			if(dashboardFilter.getChannelName()==null || (dashboardFilter.getChannelName()!=null && dashboardFilter.getChannelName().equalsIgnoreCase("all")) || (dashboardFilter.getChannelName()!=null && dashboardFilter.getChannelName().length()==0)) {
				queryString += "(a.channel_name is null or a.channel_name is not null)";
			} else if(dashboardFilter.getChannelName()!=null && dashboardFilter.getChannelName().length()>0) {
				queryString += "a.channel_name = '"+dashboardFilter.getChannelName()+"'";
			}  
			queryString += " and ";
			
			if(dashboardFilter.getFromDate()!=null && dashboardFilter.getFromDate().length()>0 && dashboardFilter.getToDate()!=null && dashboardFilter.getToDate().length()>0 ) {
				String fromDate=dashboardFilter.getFromDate();
				String toDate=dashboardFilter.getToDate();
				if(dbName.contains("oracle")) {
					try {
						SimpleDateFormat format1 = new SimpleDateFormat("MM-dd-yyyy");
						SimpleDateFormat format2 = new SimpleDateFormat("dd-MMM-yyyy");
						fromDate = format2.format(format1.parse(fromDate));
						toDate = format2.format(format1.parse(toDate));
					} catch (Exception e) {
						fromDate=dashboardFilter.getFromDate();
						toDate=dashboardFilter.getToDate();
					}
					queryString += " trunc(a.created_date) between '"+fromDate+"' AND '"+toDate+"' ";
				} else if(dbName.contains("postgresql")) {
					queryString += " a.created_date >= '"+fromDate+"' and a.created_date <= '"+toDate+"' ";
				} else {
					queryString += " a.created_date >= '"+fromDate+"' and a.created_date <= '"+toDate+"' ";
				}
			} else {
				switch (dashboardFilter.getDateRange()) {
			
				case "1":
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) - trunc(a.created_date) < 1";
					} else if(dbName.contains("postgresql")) {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 1" ;
					} else {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 1" ;
					}
					break;
				case "7":
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) - trunc(a.created_date) < 7";
					} else if(dbName.contains("postgresql")) {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 7" ;
					} else {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 7" ;
					}
					break;
				case "15":
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) - trunc(a.created_date) < 15";
					} else if(dbName.contains("postgresql")) {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 15" ;
					} else {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 15" ;
					}
					break;
				case "30":
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) - trunc(a.created_date) < 30";
					} else if(dbName.contains("postgresql")) {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 30" ;
					} else {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 30" ;
					}
					break;
				case "0":
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) = trunc(a.created_date) ";
					} else if(dbName.contains("postgresql")) {
						queryString += "date(a.created_date) = date(now())" ;
					} else {
						queryString += "date(a.created_date) = date(now())" ;
					}
					break;
				default:
					if(dbName.contains("oracle")) {
						queryString += "trunc(sysdate) - trunc(a.created_date) < 30";
					} else if(dbName.contains("postgresql")) {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 30" ;
					} else {
						queryString += "extract (days from (CURRENT_DATE ) -(a.created_date) ) < 30" ;
					}
					break;
				}
			}
			queryString += " group by a.operation_name ";
			
			logger.info("Dashboard: Third Party API Response metrics :: "+queryString);
			
			Query query = entityManager.createNativeQuery(queryString).unwrap(org.hibernate.query.NativeQuery.class);
			results = query.getResultList();
			return results;
		}
}
