package com.dom.cpumonitor;

import java.io.PrintWriter;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** CSV layout for one named host at one reading. A figure the host doesn't give is left empty. */
final class RecordingCsv {
    private static final String HEADER="Name,Time,User %,System %,I/O wait %,Stolen %,Read MB/s,Write MB/s,Memory %,Swapped in MB/s,Swapped out MB/s,Swap used MB,Run queue,Blocked";
    private RecordingCsv() { }

    static void writeHeader(PrintWriter writer) { writer.print(HEADER+"\r\n"); }
    static void writeSample(PrintWriter writer,String name,Sample s) {
        StringBuilder row=new StringBuilder(escape(name)).append(',')
            .append(LocalTime.ofInstant(Instant.ofEpochMilli(s.time()),ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        for(double value:new double[]{s.user(),s.system(),s.ioWait(),s.stolen(),s.read(),s.write(),s.memory(),s.swapIn(),s.swapOut(),s.swapUsedMb(),s.runQueue(),s.blocked()})
            row.append(',').append(Double.isNaN(value) ? "" : String.format(Locale.ROOT,"%.2f",value));
        writer.print(row.append("\r\n"));
    }
    private static String escape(String value) {
        if(!value.isEmpty() && "=+-@".indexOf(value.charAt(0))>=0) value="'"+value; // A spreadsheet would take it for a formula.
        return value.matches("(?s).*[,\"\r\n].*") ? "\""+value.replace("\"","\"\"")+"\"" : value;
    }
}
