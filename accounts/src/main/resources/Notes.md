

| Feature            | TSID(Time-sorted ID)                                              | UUID v7(128bit)                                                                                                                                                       |
|--------------------|-------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **Storage Size:**  | 8 bytes (BigInt),                                                 | 16 bytes (UUID)                                                                                                                                                       |
| **Performance:**   | Higher (smaller index),                                           | High (better than v4)                                                                                                                                                 |
| **Compatibility:** | Java-specific libraries,                                          | Global Standard (RFC 9562)                                                                                                                                            |
| **Readability:**   | Short String (01GE9V...),                                         | Classic Hex (018a...-....)                                                                                                                                            |
| **POM Dependency** | hypersistence-utils-hibernate-63                                  | java-uuid-generator                                                                                                                                                   |
| **Usage:**         | @Id  <br>  @Tsid //Auto generates a 64-bit <br/> private Long id; | - @Id <br> @GeneratedValue(generator = "uuid7") <br/> @GenericGenerator(name = "uuid7", strategy = "com.example.util.Uuid7Generator") <br/>          private UUID id; |
|                    |                                                                   |                                                                                                                                                                       |


NOTE: 
- If the application generates ID then batch process for inserts/updates also work
- Strategies(Identity, Auto, Table) batching will not work as the ID's are generated in database.
- Sequence strategy has the block size, It will make a DB call to get next block of Id's.

----------------------------------------------------------------------------------------------
DTO - Encapsulated Serialized - Standard - Remote Facade design pattern 

- Instead of returning your Entity, you create a separate "view" of that data. You map your internal Entity to a DTO, and only the DTO is serialized.

**Encapsulation:** The internal state of the Entity is hidden.

**Security:** You only include fields in the DTO that the client is allowed to see.

**Flexibility:** You can rename fields for the API without changing your database columns.
 
**Remote Facade design pattern :**  Instead of making multiple network calls, the client will make only one call
and all the internal data is fetched.(EX: DTO's: all the internal call are hidden and all requested data sent in one response )

**modelmapper / MapStruct libraries:** These libraries are used to automatically map the DTO to entities and vice versa. 


SERIALIZATION: 
Serialization is not preferred after Jackson library introduction as the binary can be easily attacked 
 and the process executes even before the code fails

1. Java Object (DTO)
2. Jackson turns it into JSON String (Text)
3. The Web Server (Tomcat) turns the Text into Bytes (UTF-8)
4. The Network Card sends the 1s and 0s.

| Feature              | Java Native Serialization               | Spring Boot Default (Jackson)    |
|----------------------|-----------------------------------------|----------------------------------|
| **Marker Interface** | implements Serializable                 | None required                    |
| **Format**           | Binary (Proprietary)                    | JSON / XML (Open Standard)       |
| **Mechanism**        | "Internal JVM ""Magic"""                | Java Reflection + Getter methods |
| **Network Protocol** | Often RMI or custom TCP                 | HTTP / REST                      |
| **Portability**      | Java Only                               | Any Language                     | 
| **Security**         | Danger                                  | Best                             |
| **Human Readable**   | No(Hard to spot attacks )               | Yes(Easy to Audit)               |
| ##Execution##        |                                         |                                  |
| **Object Creation**  | created before type check               | Created based on your class      |
| **Logic Execution**  | Runs readObject()(Dangerous)            | Runs setters /constructors       |
| **manipulation**     | can trigger  Remote code execution(RCE) | can only change data values      |
| **When it fails**    | Fail after code is executed             | Fails before logic is applied    |


-----------------------------------------------------------------------------------------------
Q. How to right size and Identify service boundaries of microservices?
- Domain-Driven Sizing 
- Event Storming Sizing (events, commands, reaction) -> (Domains)

Link: https://www.lucidchart.com/blog/ddd-event-storming

**Strangler Fig Pattern :** software migration without changing functionality of original application 


        




