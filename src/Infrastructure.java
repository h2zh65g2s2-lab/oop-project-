import java.util.*;
public abstract class Infrastructure implements Maintainable{
    private String name;
    private String location;
    private int condition; // condition 1 to 10

    private boolean  maintenanceScheduled;

    public Infrastructure(String name,String location,int condition){
        setname(name);
        setlocation(location);
        setCondition(condition);
        this.maintenanceScheduled=false;
    }

    public String getname(){
        return name;
    }
    public final void setname(String name){
        if(name ==null || name.trim().isEmpty()){
            throw new InvalidInputException("Name cannot be empty");
        }
        this.name=name.trim();
    }
public String getlocation(){
        return location;
}
public final void setlocation(String location){
        if(location == null || location.trim().isEmpty()){
            throw new InvalidInputException("Location cannot be empty");
        }
        this.location=location.trim();
}
public int getCondition(){
        return condition;
}
public final void setCondition(int condition){
        if(condition<1||condition>10){
            throw new InvalidInputException("number must be between 1 and 10");
        }
        this.condition=condition;
}

@Override
public void scheduleMaintenance(){
        maintenanceScheduled=true;
}
@Override
public boolean isMaintenanceScheduled(){
        return maintenanceScheduled;
}
    public abstract double calculateMaintenanceCost();
    public abstract String getType();
    public abstract String getDetails();
    public abstract String getExtraData();

    @Override
    public String toString() {
        return "Infrastructure{" +
                "name='" + name + '\'' +
                ", location='" + location + '\'' +
                ", condition=" + condition +
                ", maintenanceScheduled=" + maintenanceScheduled +
                '}';
    }
}
