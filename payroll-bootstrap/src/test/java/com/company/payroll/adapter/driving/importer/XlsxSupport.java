package com.company.payroll.adapter.driving.importer;

import com.alibaba.excel.EasyExcel;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;

public final class XlsxSupport {

    public static final List<String> WORK_HEAD = List.of(
            "来源系统", "源单号", "行号", "组织", "归属类型", "计薪主体ID", "班组ID", "成员",
            "工序", "数量", "单位", "作业日期", "班次", "冲销目标键", "纠错原因");

    public static final List<String> ATTENDANCE_HEAD = List.of(
            "来源系统", "源单号", "行号", "组织", "计薪主体ID", "日期", "班次", "状态",
            "出勤工时", "出勤天数", "应出勤天数");

    private XlsxSupport() {
    }

    public static byte[] workXlsx(List<List<String>> rows) {
        return xlsx(WORK_HEAD, rows);
    }

    public static byte[] attendanceXlsx(List<List<String>> rows) {
        return xlsx(ATTENDANCE_HEAD, rows);
    }

    public static byte[] xlsx(List<String> head, List<List<String>> rows) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<List<String>> headColumns = new ArrayList<>();
        for (String title : head) {
            headColumns.add(List.of(title));
        }
        EasyExcel.write(out).head(headColumns).sheet("数据").doWrite(rows);
        return out.toByteArray();
    }
}
