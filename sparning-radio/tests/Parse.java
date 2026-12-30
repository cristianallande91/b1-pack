import javax.tools.*;
import com.sun.source.util.JavacTask;
class Parse {
 public static void main(String[] paths) throws Exception {
    JavaCompiler c=ToolProvider.getSystemJavaCompiler();
    DiagnosticCollector<JavaFileObject> errors=new DiagnosticCollector<>();
    try(StandardJavaFileManager f=c.getStandardFileManager(errors,null,null)){
        ((JavacTask)c.getTask(null,f,errors,null,null,f.getJavaFileObjects(paths))).parse();
        if(!errors.getDiagnostics().isEmpty())throw new AssertionError(errors.getDiagnostics());
    }
 }
}
