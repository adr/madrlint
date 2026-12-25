package neutra1.linter.rules.impl.file;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.vladsch.flexmark.ast.Paragraph;
import com.vladsch.flexmark.ast.RefNode;
import com.vladsch.flexmark.ast.Reference;
import com.vladsch.flexmark.util.ast.Node;

import neutra1.linter.models.enums.RegexScope;
import neutra1.linter.models.enums.Section;
import neutra1.linter.models.records.BulletListItemInfo;
import neutra1.linter.models.records.LinkInfo;
import neutra1.linter.models.records.MetadataInfo;
import neutra1.linter.rules.CustomRule;
import neutra1.linter.rules.IFileRule;

public class RegexRule extends CustomRule implements IFileRule {

    private final RegexScope scope;
    private final Pattern pattern;

    private static final Pattern HTML_COMMENT = Pattern.compile("(?<=\\s)<!--.*?-->[ \\t]*|<!--.*?-->", Pattern.DOTALL);
    private static final String HARD_LINE_BREAK = "(?<!\\\\)\\\\(?=\\R)";

    public RegexRule(String ruleName, String message, List<Section> sections, boolean includeSubsections, RegexScope scope, Pattern pattern){
        super(ruleName, message, sections, includeSubsections);
        this.scope = scope;
        this.pattern = pattern;
    }

    @Override
    public void check(){
        for (Entry entry : getEntries()){
            if (!sections.isEmpty() && !isInsideSections(entry.startLineNumber())){
                continue;
            }
            // The lines are joined without their indentation and quote markers, so a pattern also matches text that wraps
            StringBuilder text = new StringBuilder();
            List<Integer> lineStarts = new ArrayList<>();
            for (String line : entry.text().split("\\R")){
                String content = lineStarts.isEmpty() ? line.stripTrailing() : line.replaceFirst("^[\\s>]+", "").stripTrailing();
                if (!text.isEmpty() && !content.isEmpty()){
                    text.append(" ");
                }
                lineStarts.add(text.length());
                text.append(content);
            }
            Matcher matcher = pattern.matcher(text);
            if (matcher.find()){
                long matchedLine = lineStarts.stream().filter(lineStart -> lineStart <= matcher.start()).count();
                report(entry.startLineNumber() + (int) matchedLine - 1);
            }
        }
    }

    private boolean isInsideSections(int lineNumber){
        for (List<Node> sectionBody : getSectionBodies()){
            for (Node node : sectionBody){
                if (node.getStartLineNumber() + 1 <= lineNumber && lineNumber <= node.getEndLineNumber() + 1){
                    return true;
                }
            }
        }
        return false;
    }

    private List<Entry> getEntries(){
        if (scope == RegexScope.HEADING){
            return traverser.getHeadingInfoList().stream().map(headingInfo -> new Entry(headingInfo.text(), headingInfo.startLineNumber())).toList();
        }
        else if (scope == RegexScope.LIST){
            return getListEntries();
        }
        else if (scope == RegexScope.LINK){
            return getLinkEntries();
        }
        else if (scope == RegexScope.METADATA){
            return getMetadataEntries();
        }
        return traverser.getParagraphInfoList().stream().map(paragraphInfo -> new Entry(removeHiddenText(paragraphInfo.text()), paragraphInfo.startLineNumber())).toList();
    }

    private List<Entry> getListEntries(){
        List<Entry> entries = new ArrayList<>();
        for (BulletListItemInfo bulletListInfo : traverser.getBulletListInfoList()){
            for (Node child : bulletListInfo.item().getChildren()){
                if (child instanceof Paragraph){
                    entries.add(new Entry(removeHiddenText(child.getChars().toString()), child.getStartLineNumber() + 1));
                }
            }
        }
        return entries;
    }

    private List<Entry> getLinkEntries(){
        List<Entry> entries = new ArrayList<>();
        for (LinkInfo linkInfo : traverser.getLinkInfoList()){
            entries.add(new Entry(linkInfo.url(), linkInfo.startLineNumber()));
        }
        for (Node node : traverser.getDocument().getDescendants()){
            if (node instanceof RefNode refNode){
                Reference reference = refNode.getReferenceNode(refNode.getDocument());
                if (reference != null){
                    entries.add(new Entry(reference.getUrl().toString(), refNode.getStartLineNumber() + 1));
                }
            }
        }
        return entries;
    }

    private List<Entry> getMetadataEntries(){
        List<Entry> entries = new ArrayList<>();
        for (MetadataInfo metadataInfo : traverser.getMetadataInfoList()){
            String[] lines = metadataInfo.content().split("\n");
            for (int i = 0; i < lines.length; i++){
                if (!lines[i].isBlank() && !lines[i].strip().equals("---")){
                    entries.add(new Entry(lines[i], metadataInfo.startLineNumber() + i + 1));
                }
            }
        }
        return entries;
    }

    // The line breaks stay, because they give the line of a match
    private String removeHiddenText(String text){
        String visibleText = HTML_COMMENT.matcher(text).replaceAll(comment -> comment.group().replaceAll(".", ""));
        return visibleText.replaceAll(HARD_LINE_BREAK, "");
    }

    private record Entry(String text, int startLineNumber){}
}
