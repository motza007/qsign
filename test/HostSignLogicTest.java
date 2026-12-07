import com.pmdeveloper.qsign.SignCore;
import com.pmdeveloper.qsign.SignModels.InkColor;
import com.pmdeveloper.qsign.SignModels.PagePlacement;
import com.pmdeveloper.qsign.SignModels.PlacementType;
import com.pmdeveloper.qsign.SignModels.SavedSignature;
import com.pmdeveloper.qsign.SignModels.StrokePoint;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class HostSignLogicTest {

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAILED: " + msg);
    }

    public static void main(String[] args) {
        // 1. Saved signature strokes clamping
        SavedSignature sig = new SavedSignature("CEO");
        check(sig.isEmpty(), "initially empty");
        sig.strokes.add(Collections.singletonList(new StrokePoint(-0.2f, 1.5f)));
        check(!sig.isEmpty(), "non-empty after stroke");
        check(sig.strokes.get(0).get(0).nx == 0f && sig.strokes.get(0).get(0).ny == 1f, "stroke clamped 0..1");

        // 2. Multi-page placement filtering
        List<PagePlacement> list = new ArrayList<>();
        list.add(SignCore.createSignaturePlacement(0, 0.5f, 0.8f, 1.2f, InkColor.INDIGO, sig));
        list.add(SignCore.createStampPlacement(1, 0.3f, 0.25f, "APPROVED", InkColor.CRIMSON));
        list.add(SignCore.createTextPlacement(1, 0.7f, 0.9f, "07/12/2026", InkColor.BLACK));

        check(SignCore.filterByPage(list, 0).size() == 1, "page 0 has 1 placement");
        check(SignCore.filterByPage(list, 1).size() == 2, "page 1 has 2 placements");

        // 3. Hit-testing isolation per page
        PagePlacement hitP0 = SignCore.findTopHit(list, 0, 0.5f, 0.8f);
        check(hitP0 != null && hitP0.type == PlacementType.SIGNATURE, "hit page 0 signature");
        check(SignCore.findTopHit(list, 1, 0.5f, 0.8f) == null, "page 1 should miss page 0 item");

        // 4. Stamp presets present & todayDate non-empty
        check(SignCore.EXECUTIVE_STAMPS_EN.length >= 5, "EN stamps");
        check(SignCore.EXECUTIVE_STAMPS_TH.length >= 5, "TH stamps");
        check(SignCore.todayDate().length() == 10, "dd/MM/yyyy format");

        System.out.println("HostSignLogicTest: ALL 4 TESTS PASSED");
    }
}
