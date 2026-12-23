package indi.wenyan.judou;

import indi.wenyan.judou.api.compile.IWenyanBytecode;
import indi.wenyan.judou.api.compile.WenyanCompiler;
import indi.wenyan.judou.runtime.function_impl.WenyanFrame;
import indi.wenyan.judou.runtime.function_impl.WenyanSwitchInlineRunner;
import indi.wenyan.judou.test_utils.NoScheProgram;
import indi.wenyan.judou.test_utils.TestPlatform;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertNull;

class RunnerBenchmarkTest {

    // 单次 run 的上限足够跑完所有基准；runner 在程序返回时会提前结束。
    private static final int STEP_LIMIT = 1_000_000_000;
    private static final int ROUNDS = 5;

    // 整数运算与函数调用：900000 遍，每遍调用 2 个函数并遍历 5 元数组。
    private static final String DHRYSTONE = """
            注曰「「整數與函數呼叫基準，九十萬遍」」。
            
            吾有一列名之曰「表」充之以三以七以十一以十三以十七
            
            吾有一術。名之曰「混」。欲行是術。必先得二數。曰「甲」。曰「乙」。是術曰。
            	乘「甲」以三。名之曰「左」。
            	乘「乙」以五。名之曰「右」。
            	加「左」以「右」。名之曰「合」。
            	除「合」以九十七。所餘幾何。名之曰「餘」。
            	吾有一數。名之曰「終」。
            	若「餘」大於五十者。
            		減「餘」以四十一。昔之「終」者。今其是矣。
            	若非。
            		加「餘」以七。昔之「終」者。今其是矣。
            	也。
            	乃得「終」。
            是謂「混」之術也。
            
            吾有一術。名之曰「步」。欲行是術。必先得一數。曰「丙」。是術曰。
            	加「丙」以一。名之曰「丁」。
            	施「混」於「丙」於「丁」。名之曰「回」。
            	若「回」小於二十者。
            		加「回」以一百。昔之「回」者。今其是矣。
            	也。
            	乃得「回」。
            是謂「步」之術也。
            
            吾有一術。名之曰「列和」。是術曰。
            	吾有一數。名之曰「和」。
            	凡「表」中之「元」。
            		加「和」以「元」。昔之「和」者。今其是矣。
            	云云。
            	乃得「和」。
            是謂「列和」之術也。
            
            吾有一數。名之曰「總」。
            吾有一數。名之曰「計」。
            為是九十萬遍。
            	加「計」以一。昔之「計」者。今其是矣。
            	施「步」於「計」。名之曰「單」。
            	施「列和」。名之曰「和」。
            	加「單」以「和」。名之曰「塊」。
            	加「總」以「塊」。昔之「總」者。今其是矣。
            云云。
            書「總」。
            """;

    // 浮点运算：五百万遍 logistic 映射，每遍 3 次乘減與 1 次累加。
    private static final String WHETSTONE = """
            注曰「「浮點基準：x <- 3.7*x*(1-x)，累加五百萬次」」。
            吾有一數。曰〇又五分。名之曰「甲」。
            吾有一數。曰三又七分。名之曰「乙」。
            吾有一數。曰一又〇分。名之曰「丙」。
            吾有一數。曰〇又〇分。名之曰「總」。
            為是五百萬遍。
            	減「丙」以「甲」。名之曰「丁」。
            	乘「甲」以「乙」。名之曰「戊」。
            	乘「戊」以「丁」。名之曰「己」。
            	昔之「甲」者。今「己」是矣。
            	加「總」以「甲」。名之曰「庚」。
            	昔之「總」者。今「庚」是矣。
            云云。
            書「總」。
            """;

    // 回溯搜索：八皇后重复 300 遍，用三个列表分别记录列与两条对角线的占用。
    private static final String N_QUEENS = """
            注曰「「八皇后回溯，計解法之數」」。
            
            吾有一列。名之曰「縱旗」。
            充「縱旗」以陰以陰以陰以陰以陰以陰以陰以陰。
            吾有一列。名之曰「斜一旗」。
            充「斜一旗」以陰以陰以陰以陰以陰以陰以陰以陰以陰以陰以陰以陰以陰以陰以陰以陰。
            吾有一列。名之曰「斜二旗」。
            充「斜二旗」以陰以陰以陰以陰以陰以陰以陰以陰以陰以陰以陰以陰以陰以陰以陰以陰。
            
            吾有一術。名之曰「行」。
            欲行是術。必先得一數。曰「行號」。乃行是術曰。
                若「行號」大於八者。
                    乃得一。
                也。
                吾有一數。名之曰「總」。
                吾有一數。名之曰「列號」。
                吾有一數。名之曰「斜一」。
                吾有一數。名之曰「斜二」。
                吾有一數。名之曰「下」。
                恆為是。
                    加「列號」以一。昔之「列號」者。今其是矣。
                    若「列號」大於八者。
                        乃止。
                    也。
                    夫「列號」。
                    若「縱旗」之其等於陰者。
                        加「行號」以「列號」。昔之「斜一」者。今其是矣。
                        夫「斜一」。
                        若「斜一旗」之其等於陰者。
                            加「行號」以八。減其以「列號」。昔之「斜二」者。今其是矣。
                            夫「斜二」。
                            若「斜二旗」之其等於陰者。
                                夫「列號」。昔之「縱旗」之其者。今陽是矣。
                                夫「斜一」。昔之「斜一旗」之其者。今陽是矣。
                                夫「斜二」。昔之「斜二旗」之其者。今陽是矣。
                                加「行號」以一。施「行」於其。昔之「下」者。今其是矣。
                                加「總」以「下」。昔之「總」者。今其是矣。
                                夫「列號」。昔之「縱旗」之其者。今陰是矣。
                                夫「斜一」。昔之「斜一旗」之其者。今陰是矣。
                                夫「斜二」。昔之「斜二旗」之其者。今陰是矣。
                            也。
                        也。
                    也。
                云云。
                乃得「總」。
            是謂「行」之術也。
            
            吾有一數。名之曰「解」。
            為是三百遍。
                施「行」於一。昔之「解」者。今其是矣。
            云云。
            書「解」。
            """;

    // 800×800 网格，每像素最多迭代 16 次；只累计逃逸迭代数，避免输出大量字符影响计时。
    private static final String MANDELBROT = """
            注曰「「八百乘八百之曼德博集，計逃逸次數之和」」
            
            吾有一數。曰零又〇分。名之曰「x」。
            吾有一數。曰零又〇分。名之曰「y」。
            吾有一數。曰零又〇分。名之曰「cr」。
            吾有一數。曰零又〇分。名之曰「ci」。
            吾有一數。曰零又〇分。名之曰「zr」。
            吾有一數。曰零又〇分。名之曰「zi」。
            吾有一數。曰零又〇分。名之曰「zr2」。
            吾有一數。曰零又〇分。名之曰「zi2」。
            吾有一數。曰零又〇分。名之曰「m」。
            吾有一數。曰零又〇分。名之曰「nzr」。
            吾有一數。曰零又〇分。名之曰「nzi」。
            吾有一數。曰零又〇分。名之曰「t」。
            吾有一數。曰零。名之曰「it」。
            吾有一數。曰零。名之曰「sum」。
            
            恆為是。
                若「y」不小於八百者。乃止。也。
                乘「y」以四。名之曰「t」。
                除「t」以八百。名之曰「t」。
                減「t」以二。名之曰「ci」。
                昔之「x」者。今零又〇分是矣。
                恆為是。
                    若「x」不小於八百者。乃止。也。
                    乘「x」以四。名之曰「t」。
                    除「t」以八百。名之曰「t」。
                    減「t」以二。名之曰「cr」。
                    昔之「zr」者。今零又〇分是矣。
                    昔之「zi」者。今零又〇分是矣。
                    昔之「it」者。今零是矣。
                    恆為是。
                        若「it」不小於十六者。乃止。也。
                        乘「zr」以「zr」。名之曰「zr2」。
                        乘「zi」以「zi」。名之曰「zi2」。
                        加「zr2」以「zi2」。名之曰「m」。
                        若「m」大於四者。乃止。也。
                        乘「zr」以「zi」。名之曰「t」。
                        乘「t」以二。名之曰「t」。
                        加「t」以「ci」。名之曰「nzi」。
                        減「zr2」以「zi2」。名之曰「t」。
                        加「t」以「cr」。名之曰「nzr」。
                        昔之「zr」者。今「nzr」是矣。
                        昔之「zi」者。今「nzi」是矣。
                        加「it」以一。名之曰「t」。昔之「it」者。今「t」是矣。
                    云云。
                    加「sum」以「it」。名之曰「t」。昔之「sum」者。今「t」是矣。
                    加「x」以一。名之曰「t」。昔之「x」者。今「t」是矣。
                云云。
                加「y」以一。名之曰「t」。昔之「y」者。今「t」是矣。
            云云。
            書「sum」。
            """;

    // 六十四点基二 FFT 跑三千遍，以 Parseval 和作为校验和。
    private static final String FFT = """
            注曰「「迭代基二快速傅立葉變換，六十四點，行三千番」」。
            
            吾有一數。名之曰「校」。
            
            吾有一列。名之曰「弦實」。
            吾有一列。名之曰「弦虛」。
            充「弦實」以一。
            充「弦虛」以零。
            
            有數零又九分九釐五毫一絲八忽四微七纖二沙七塵。名之曰「餘弦」。
            有數零又九釐八毫一忽七微一纖四沙。名之曰「正弦」。
            
            有數一。名之曰「甲」。
            有數零。名之曰「乙」。
            為是三十一遍。
                乘「甲」以「餘弦」。名之曰「丙」。
                乘「乙」以「正弦」。名之曰「丁」。
                減「丙」以「丁」。名之曰「戊」。
                乘「甲」以「正弦」。名之曰「己」。
                乘「乙」以「餘弦」。名之曰「庚」。
                加「己」以「庚」。名之曰「辛」。
                昔之「甲」者今「戊」是矣。
                昔之「乙」者今「辛」是矣。
                充「弦實」以「甲」。
                充「弦虛」以「乙」。
            云云。
            
            為是三千遍。
                吾有一列。名之曰「實」。
                吾有一列。名之曰「虛」。
                吾有一數。名之曰「暫一」。
                吾有一數。名之曰「暫二」。
                吾有一數。名之曰「暫三」。
                吾有一數。名之曰「暫四」。
                吾有一數。名之曰「wr」。
                吾有一數。名之曰「wi」。
                吾有一數。名之曰「ur」。
                吾有一數。名之曰「ui」。
                吾有一數。名之曰「vr」。
                吾有一數。名之曰「vi」。
                吾有一數。名之曰「ar」。
                吾有一數。名之曰「ai」。
                有數一。名之曰「填」。
                為是六十四遍。
                    充「實」以「填」。
                    充「虛」以零。
                    加「填」以一。昔之「填」者今其是矣。
                云云。
            
                有數零。名之曰「逆」。
                為是六十四遍。
                    有數零。名之曰「位」。
                    有數零。名之曰「反」。
                    昔之「位」者今「逆」是矣。
                    為是六遍。
                        除「位」以二所餘幾何。名之曰「餘」。
                        乘「反」以二。名之曰「倍」。
                        加「倍」以「餘」。昔之「反」者今其是矣。
                        除「位」以二。名之曰「縮」。
                        昔之「位」者今「縮」是矣。
                    云云。
                    若「逆」小於「反」者。
                        加「逆」以一。名之曰「址一」。
                        加「反」以一。名之曰「址二」。
                        夫「址一」。
                        昔之「暫一」者。今「實」之其是矣。
                        夫「址二」。
                        昔之「暫二」者。今「實」之其是矣。
                        夫「址一」。昔之「實」之其者今「暫二」是矣。
                        夫「址二」。昔之「實」之其者今「暫一」是矣。
                        夫「址一」。
                        昔之「暫三」者。今「虛」之其是矣。
                        夫「址二」。
                        昔之「暫四」者。今「虛」之其是矣。
                        夫「址一」。昔之「虛」之其者今「暫四」是矣。
                        夫「址二」。昔之「虛」之其者今「暫三」是矣。
                    云云。
                    加「逆」以一。昔之「逆」者今其是矣。
                云云。
            
                有數二。名之曰「段」。
                為是六遍。
                    除「段」以二。名之曰「半」。
                    除六十四以「段」。名之曰「步」。
                    有數零。名之曰「起」。
                    為是「步」遍。
                        有數零。名之曰「序」。
                        為是「半」遍。
                            加「起」以「序」。名之曰「和址」。
                            加「和址」以一。名之曰「址一」。
                            加「址一」以「半」。名之曰「址二」。
                            乘「序」以「步」。名之曰「弦址」。
                            加「弦址」以一。名之曰「弦位」。
                            夫「弦位」。
                            昔之「wr」者。今「弦實」之其是矣。
                            夫「弦位」。
                            昔之「wi」者。今「弦虛」之其是矣。
                            夫「址一」。
                            昔之「ur」者。今「實」之其是矣。
                            夫「址一」。
                            昔之「ui」者。今「虛」之其是矣。
                            夫「址二」。
                            昔之「vr」者。今「實」之其是矣。
                            夫「址二」。
                            昔之「vi」者。今「虛」之其是矣。
                            乘「vr」以「wr」。名之曰「p1」。
                            乘「vi」以「wi」。名之曰「p2」。
                            減「p1」以「p2」。名之曰「tr」。
                            乘「vr」以「wi」。名之曰「p3」。
                            乘「vi」以「wr」。名之曰「p4」。
                            加「p3」以「p4」。名之曰「ti」。
                            加「ur」以「tr」。名之曰「ar1」。
                            減「ur」以「tr」。名之曰「ar2」。
                            加「ui」以「ti」。名之曰「ai1」。
                            減「ui」以「ti」。名之曰「ai2」。
                            夫「址一」。昔之「實」之其者今「ar1」是矣。
                            夫「址一」。昔之「虛」之其者今「ai1」是矣。
                            夫「址二」。昔之「實」之其者今「ar2」是矣。
                            夫「址二」。昔之「虛」之其者今「ai2」是矣。
                            加「序」以一。昔之「序」者今其是矣。
                        云云。
                        加「起」以「段」。昔之「起」者今其是矣。
                    云云。
                    乘「段」以二。昔之「段」者今其是矣。
                云云。
            
                有數零。名之曰「和」。
                有數一。名之曰「k」。
                為是六十四遍。
                    夫「k」。
                    昔之「ar」者。今「實」之其是矣。
                    夫「k」。
                    昔之「ai」者。今「虛」之其是矣。
                    乘「ar」以「ar」。名之曰「sq1」。
                    乘「ai」以「ai」。名之曰「sq2」。
                    加「sq1」以「sq2」。名之曰「sq」。
                    加「和」以「sq」。昔之「和」者今其是矣。
                    加「k」以一。昔之「k」者今其是矣。
                云云。
                加「校」以「和」。昔之「校」者今其是矣。
            云云。
            
            加「校」以零又五分。名之曰「校二」。
            除「校二」以一億所餘幾何。名之曰「果」。
            書「果」。
            """;

    @Test
    void dhrystone() {
        benchmark("Dhrystone", DHRYSTONE);
    }

    @Test
    void whetstone() {
        benchmark("Whetstone", WHETSTONE);
    }

    @Test
    void nQueens() {
        benchmark("N-Queens", N_QUEENS);
    }

    @Test
    void mandelbrot() {
        benchmark("Mandelbrot", MANDELBROT);
    }

    @Test
    void fft() {
        benchmark("FFT", FFT);
    }

    private void benchmark(String name, String code) {
        IWenyanBytecode bytecode = new WenyanCompiler().compile(code).bytecode();

        {
            // warmup
            NoScheProgram program = new NoScheProgram();
            TestPlatform platform = (TestPlatform) program.getPlatform();
            WenyanSwitchInlineRunner<NoScheProgram.SimpleThread> runner = new WenyanSwitchInlineRunner<>(
                    WenyanFrame.ofCode(bytecode), platform.initEnvironment());
            runner.setThread(program.getThread());
            runner.run(STEP_LIMIT);
        }

        Object profiler = startProfiler(name);
        long totalNanos = 0;
        int totalSteps = 0;
        TestPlatform lastPlatform = null;
        try {
            // 每轮都换新的 runner，因为 runner 跑到程序返回后 frame 已经为空。
            for (int round = 0; round < ROUNDS; round++) {
                NoScheProgram program = new NoScheProgram();
                TestPlatform platform = (TestPlatform) program.getPlatform();
                WenyanSwitchInlineRunner<NoScheProgram.SimpleThread> runner = new WenyanSwitchInlineRunner<>(
                        WenyanFrame.ofCode(bytecode),
                        platform.initEnvironment());
                runner.setThread(program.getThread());

                long start = System.nanoTime();
                totalSteps += runner.run(STEP_LIMIT);
                totalNanos += System.nanoTime() - start;
                assertNull(platform.error, name + " failed: " + platform.error);
                lastPlatform = platform;
            }
        } finally {
            stopProfiler(profiler);
        }

        System.out.printf(Locale.ROOT, "%-10s %d x %10d steps  %10.2f ms  result=%s%n",
                name, ROUNDS, totalSteps, totalNanos / 1_000_000.0, lastPlatform.output);
    }

    // async-profiler 是可选依赖，反射加载可以让没有它时测试照常运行。
    private static Object startProfiler(String name) {
        try {
            Class<?> type = Class.forName("one.profiler.AsyncProfiler");
            Object profiler = type.getMethod("getInstance").invoke(null);
            type.getMethod("execute", String.class).invoke(profiler,
                    "start,jfr,event=cpu,interval=5ms,file=" + name.toLowerCase(Locale.ROOT) + "-%p.jfr");
            return profiler;
        } catch (ReflectiveOperationException | RuntimeException ignore) {
            return null;
        }
    }

    private static void stopProfiler(Object profiler) {
        if (profiler == null)
            return;
        try {
            profiler.getClass().getMethod("execute", String.class).invoke(profiler, "stop");
        } catch (ReflectiveOperationException | RuntimeException ignore) {
        }
    }
}
