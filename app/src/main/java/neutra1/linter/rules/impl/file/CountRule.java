package neutra1.linter.rules.impl.file;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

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

    private static final String TABLE_DELIMITER_ROW = "\\s*\\|?\\s*:?-+:?\\s*(\\|\\s*:?-+:?\\s*)*\\|?\\s*";

    public CountRule(String ruleName, String message, List<Section> sections, boolean includeSubsections, CountUnit unit, int most){
        super(ruleName, message, sections, includeSubsections);
        this.unit = unit;
        this.most = most;
    }

    @Override
    public void check(){
        // A subsection can be in two of the sections
        Set<Node> excessNodes = new LinkedHashSet<>();
        for (List<Node> sectionBody : getSectionBodies()){
            List<Node> countedNodes = (unit == CountUnit.PARAGRAPH) ? getParagraphs(sectionBody) : getFencedCodeBlocks(sectionBody);
            countedNodes.stream().skip(most).forEach(node -> excessNodes.add(node));
        }
        excessNodes.forEach(node -> report(node.getStartLineNumber() + 1));
    }

    private List<Node> getParagraphs(List<Node> sectionBody){
        return sectionBody.stream().filter(node -> node instanceof Paragraph && !isTable(node)).toList();
    }

    // The parser reads a table as a paragraph
    private boolean isTable(Node paragraph){
        String[] lines = paragraph.getChars().toString().split("\\R");
        return lines.length > 1 && lines[1].matches(TABLE_DELIMITER_ROW);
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
