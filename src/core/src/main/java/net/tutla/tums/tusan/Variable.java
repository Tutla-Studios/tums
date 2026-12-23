package net.tutla.tums.tusan;

import java.util.HashMap;
import java.util.Map;

/// A variable of a script: a name, a value and properties. A player, an entity, an item and a block are one too, whose value is itself.
public class Variable {

    /// Its name
    public String name;
    /// Its value, like the `value` of an `Expression`
    public Object value;
    /// Its properties by name, or `null` if it cannot have any
    public Map<String, Variable> properties;
    /// Creates a variable with these properties, or with none yet when they are `null`
    public Variable(String name, Object value, HashMap<String, Variable> properties){
        this.name = name;
        this.value = value;
        if (properties == null){
            this.properties = new HashMap<String, Variable>();
        } else {
            this.properties = properties;
        }
    }

    /// Creates a variable that cannot have properties
    public Variable(String name, Object value){
        this.name = name;
        this.value = value;
        this.properties = null;
    }

    /// Sets a property, and makes the variable its own value
    public void updateProperty(String name, Variable value){
        this.value = this;
        this.properties.put(name, value);
    }

    /// Sets a property, and makes the variable its own value
    public void updateProperty(String name, Object value){
        this.value = this;
        this.properties.put(name, new Variable(name, value));
    }

    /// Returns its value
    public Object getValue(){
        // TODO: support for custom types
        return this.value;
    }


}
