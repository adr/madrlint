package neutra1.linter.rules;

import java.util.List;

import com.vladsch.flexmark.util.ast.Node;

import neutra1.linter.models.enums.Section;
import neutra1.linter.models.records.Violation;

public abstract class CustomRule extends AbstractRule {

    protected final String ruleType = "Custom Rule";
    protected final List<Section> sections;
    private final boolean includeSubsections;
    private final String ruleName;
    private final String message;

    private static final int NO_RULE_NUMBER = -1;

    public CustomRule(String ruleName, String message, List<Section> sections, boolean includeSubsections){
        super();
        this.ruleName = ruleName;
        this.message = message;
        this.sections = sections;
        this.includeSubsections = includeSubsections;
    }

    @Override
    public int getRuleNumber(){
        return NO_RULE_NUMBER;
    }

    protected List<List<Node>> getSectionBodies(){
        return traverser.getHeadingInfoList().stream()
            .filter(headingInfo -> sections.stream().anyMatch(section -> section.matches(headingInfo.text())))
            .map(headingInfo -> (includeSubsections) ? headingInfo.bodyWithSubsections() : headingInfo.body())
            .toList();
    }

    protected void report(int lineNumber){
        report(lineNumber, message);
    }

    protected void report(int lineNumber, String message){
        reporter.report(new Violation(ruleName, message, lineNumber));
    }
}
