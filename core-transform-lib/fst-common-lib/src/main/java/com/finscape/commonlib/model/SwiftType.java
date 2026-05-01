package com.finscape.commonlib.model;

public enum SwiftType
{
    
    PACS( "PACS" ), MT( "MT" );
    
    private String type;

    private SwiftType( String type )
    {
        this.setType( type );
    }

    public String value()
    {
        return name();
    }

    public static SwiftType fromValue( String v )
    {
        return valueOf( v );
    }

    public String getType()
    {
        return type;
    }

    public void setType( String type )
    {
        this.type = type;
    }
}
