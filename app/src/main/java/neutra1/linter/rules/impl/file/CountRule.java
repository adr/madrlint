package neutra1.linter.rules.impl.file;

import java.util.ArrayList;
import java.util.List;

import com.vladsch.flexmark.ast.FencedCodeBlock;
import com.vladsch.flexmark.ast.Paragraph;
import com.vladsch.flexmark.util.ast.Node;

import neutra1.linter.models.enums.CountUnit;
import neutra1.linter.models.enums.Section;
import neutra1.linter.rules.CustomRule;
import neutra1.linter.rules.IFileRule;

public class CountRule extends CustomRule implements IFileRule {

    private final CountUnit unit;
    private final int most;

    public CountRule(String ruleName, String message, List<Section> sections, boolean includeSubsections, CountUnit unit, int most){
        super(ruleName, message, sections, includeSubsections);
        this.unit = unit;
        this.most = most;
    }

    @Override
    public void check(){
        for (List<Node> sectionBody : getSectionBodies()){
            List<Node> countedNodes = (unit == CountUnit.PARAGRAPH) ? getParagraphs(sectionBody) : getFencedCodeBlocks(sectionBody);
            countedNodes.stream().skip(most).forEach(node -> report(node.getStartLineNumber() + 1));
        }
    }

    private List<Node> getParagraphs(List<Node> sectionBody){
        return sectionBody.stream().filter(node -> node instanceof Paragraph).toList();
    }

    private List<Node> getFencedCodeBlocks(List<Node> sectionBody){
        List<Node> fencedCodeBlocks = new ArrayList<>();
        for (Node node : sectionBody){
            if (node instanceof FencedCodeBlock){
                fencedCodeBlocks.add(node);
            }
            for (Node descendant : node.getDescendants()){
                if (descendant instanceof FencedCodeBlock){
                    fencedCodeBlocks.add(descendant);
                }
            }
        }
        return fencedCodeBlocks;
    }
}
