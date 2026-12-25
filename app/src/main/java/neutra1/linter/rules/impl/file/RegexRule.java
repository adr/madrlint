package neutra1.linter.rules.impl.file;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.vladsch.flexmark.ast.Code;
import com.vladsch.flexmark.ast.Heading;
import com.vladsch.flexmark.ast.ListItem;
import com.vladsch.flexmark.ast.Paragraph;
import com.vladsch.flexmark.ast.RefNode;
import com.vladsch.flexmark.ast.Reference;
import com.vladsch.flexmark.ext.yaml.front.matter.YamlFrontMatterBlock;
import com.vladsch.flexmark.util.ast.Node;
import com.vladsch.flexmark.util.sequence.BasedSequence;

import neutra1.linter.models.enums.RegexScope;
import neutra1.linter.models.enums.Section;
import neutra1.linter.models.records.LinkInfo;
import neutra1.linter.rules.CustomRule;
import neutra1.linter.rules.IFileRule;

public class RegexRule extends CustomRule implements IFileRule {

    private final RegexScope scope;
    private final Pattern pattern;

    // An HTML comment, or the backslash of a hard line break, that no backslash escapes, then the spaces after it.
    // The parser is not used for the comments, because it reads one that contains '--' as text
    private static final Pattern HIDDEN_TEXT = Pattern.compile("(?<=(?<!\\\\)(?:\\\\\\\\){0,9})(<!--.*?-->|\\\\(?=\\R))([ \\t]*)", Pattern.DOTALL);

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
            try {
                if (matcher.find()){
                    long matchedLine = lineStarts.stream().filter(lineStart -> lineStart <= matcher.start()).count();
                    report(entry.startLineNumber() + (int) matchedLine - 1);
                }
            }
            catch (StackOverflowError e){
                report(entry.startLineNumber(), "The pattern overflows the stack on this text. Use a simpler pattern.");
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
        if (scope == RegexScope.LINK){
            return getLinkEntries();
        }
        else if (scope == RegexScope.METADATA){
            return getMetadataEntries();
        }
        List<Entry> entries = new ArrayList<>();
        for (Node node : traverser.getDocument().getDescendants()){
            if (scope == RegexScope.HEADING && node instanceof Heading heading){
                entries.add(new Entry(getVisibleText(heading, heading.getText()), heading.getStartLineNumber() + 1));
            }
            else if (node instanceof Paragraph && (scope == RegexScope.PARAGRAPH || (scope == RegexScope.LIST && node.getParent() instanceof ListItem))){
                entries.add(new Entry(getVisibleText(node, node.getChars()), node.getStartLineNumber() + 1));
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
        for (Node node : traverser.getDocument().getDescendants()){
            if (node instanceof YamlFrontMatterBlock){
                String[] lines = node.getChars().toString().split("\n");
                for (int i = 0; i < lines.length; i++){
                    if (!lines[i].isBlank() && !lines[i].strip().equals("---")){
                        entries.add(new Entry(lines[i], node.getStartLineNumber() + i + 1));
                    }
                }
            }
        }
        return entries;
    }

    /**
     * Returns the source of a paragraph or a heading without its hidden text.
     * The line breaks stay, because they give the line of a match.
     */
    private String getVisibleText(Node block, BasedSequence source){
        StringBuilder visibleText = new StringBuilder();
        Matcher hiddenText = HIDDEN_TEXT.matcher(source);
        int position = 0;
        int searchStart = 0;
        while (hiddenText.find(searchStart)){
            if (isInsideCode(block, source.getStartOffset() + hiddenText.start())){
                searchStart = hiddenText.start() + 1;
                continue;
            }
            visibleText.append(source, position, hiddenText.start());
            boolean isAfterSpace = visibleText.isEmpty() || Character.isWhitespace(visibleText.charAt(visibleText.length() - 1));
            visibleText.append(hiddenText.group(1).replaceAll(".", ""));
            if (!isAfterSpace){
                visibleText.append(hiddenText.group(2));
            }
            position = hiddenText.end();
            searchStart = position;
        }
        return visibleText.append(source, position, source.length()).toString();
    }

    private boolean isInsideCode(Node block, int offset){
        for (Node node : block.getDescendants()){
            if (node instanceof Code && node.getStartOffset() <= offset && offset < node.getEndOffset()){
                return true;
            }
        }
        return false;
    }

    private record Entry(String text, int startLineNumber){}
}
