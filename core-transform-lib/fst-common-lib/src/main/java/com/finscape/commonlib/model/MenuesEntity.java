package com.finscape.commonlib.model;

import java.io.Serializable;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.NamedNativeQueries;
import jakarta.persistence.NamedNativeQuery;
import jakarta.persistence.Table;

import com.finscape.commonlib.dto.CbsUserMenuDto;

import jakarta.persistence.SqlResultSetMappings;
import jakarta.persistence.SqlResultSetMapping;
import jakarta.persistence.ConstructorResult;
import jakarta.persistence.ColumnResult;

import lombok.Data;

@Entity



@SqlResultSetMappings({ 
    @SqlResultSetMapping(name = "findMenus",
            classes = {@ConstructorResult(targetClass=CbsUserMenuDto.class,
            columns = {@ColumnResult(name="menuId", type = Long.class),
                       @ColumnResult(name="parentMenuId", type = Long.class),
                       @ColumnResult(name="menuName", type = String.class),
                       @ColumnResult(name="displayOrder", type = Long.class),
                       @ColumnResult(name="userPermission", type = String.class),
                       @ColumnResult(name="menuKey", type = String.class)
            })} )
    })

@NamedNativeQueries(value = {
	    
        @NamedNativeQuery(name = "findMenu", query = ""
        		+"select  cm.menu_id as menuId,cm.parent_menu_id as parentMenuId,cm.menu_name as menuName,cm.menu_key as menuKey,cm.display_order as displayOrder, rm.op_permission as userPermission from cbs_menus cm, configurator_role cr, role_menu_map rm, cbs_apimgr_user_role_map ur where cm.menu_id = rm.menu_id and cr.authorized_status = 'A' and ur.user_id = :userId and ur.user_version_no = :versionNo and cr.version_no = :rversionNo and rm.version_no = :rversionNo and cr.role_id = :roleId and ur.role_id = :roleId and rm.role_id = :roleId and cr.role_id = :roleId AND cm.active_status = 'Y' " ,
        resultSetMapping = "findMenus")
})

@Table(name="CBS_MENUS")
@Data
public class MenuesEntity implements Serializable{
	
	
	private static final long serialVersionUID = 1L;

	@Id
	private long menuId;
	
	private String menuName;
	
	private String activeStatus;
	
	private String defaultPermission;
	
	private String menuKey;
	
	private long displayOrder;
	
	private long parentMenuId;

}
