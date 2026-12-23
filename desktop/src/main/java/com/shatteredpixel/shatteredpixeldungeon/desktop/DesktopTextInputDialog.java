/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 本文件为模组新增：桌面端「系统文本输入框」。
 * 原因：libGDX 的 LWJGL3 后端（GLFW 3.3）在 Windows 上不处理输入法，IME 上屏的中文/日文/韩文
 * 走 WM_IME_CHAR，GLFW 只消费 WM_CHAR → 游戏内 TextField 收不到汉字（粘贴能用是因为剪贴板不经 IME）。
 * 这里借 AWT/Swing 的原生输入组件拿到完整的输入法能力。
 *
 * 本类被 DesktopPlatformSupport 以反射方式调用（见那里的注释）：即使运行环境缺少 java.desktop，
 * 也只会在真正弹框时抛错，不会拖垮整个游戏的类加载。
 */

package com.shatteredpixel.shatteredpixeldungeon.desktop;

import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.concurrent.atomic.AtomicReference;

public class DesktopTextInputDialog {

	/** 阻塞调用线程，弹出模态系统输入框；返回输入文本，用户取消/平台异常时返回 null。 */
	public static String show(final String title, final String message, final String initialValue,
	                          final int maxLength, final boolean multiline) {
		final AtomicReference<String> result = new AtomicReference<>(null);
		final AtomicReference<Throwable> error = new AtomicReference<>(null);
		try {
			// 必须在 EDT 上建窗；用 invokeAndWait 让本方法阻塞到窗口关闭（与原生文件对话框一致）
			SwingUtilities.invokeAndWait(new Runnable() {
				@Override
				public void run() {
					try {
						result.set(build(title, message, initialValue, maxLength, multiline));
					} catch (Throwable t) {
						error.set(t);
					}
				}
			});
		} catch (Throwable t) {
			return null;
		}
		return error.get() == null ? result.get() : null;
	}

	private static String build(String title, String message, String initialValue,
	                            int maxLength, boolean multiline) {
		JTextField field = new JTextField(initialValue == null ? "" : initialValue, 24);
		((AbstractDocument) field.getDocument()).setDocumentFilter(new LengthFilter(maxLength));

		JTextArea area = null;
		if (multiline) {
			area = new JTextArea(initialValue == null ? "" : initialValue, 6, 24);
			area.setLineWrap(true);
			area.setWrapStyleWord(true);
			((AbstractDocument) area.getDocument()).setDocumentFilter(new LengthFilter(maxLength));
		}

		JPanel content = new JPanel(new BorderLayout(0, 6));
		if (message != null && !message.isEmpty()) {
			content.add(new JLabel(message), BorderLayout.NORTH);
		}
		if (multiline) {
			JScrollPane scroll = new JScrollPane(area);
			scroll.setPreferredSize(new Dimension(360, 120));
			content.add(scroll, BorderLayout.CENTER);
		} else {
			content.add(field, BorderLayout.CENTER);
		}

		JOptionPane pane = new JOptionPane(content, JOptionPane.PLAIN_MESSAGE, JOptionPane.OK_CANCEL_OPTION);
		JDialog dialog = pane.createDialog(title == null ? "" : title);
		dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
		dialog.setAlwaysOnTop(true);

		// 让输入框拿到焦点，玩家开窗即可直接打字/切输入法
		// 注意：area 在方法内被重新赋值（非 effectively final），不能直接在匿名内部类里引用，
		// 故先在外部取出目标组件再捕获（行为完全一致：焦点目标在开窗时不会变化）。
		final java.awt.Component focusTarget = multiline ? (java.awt.Component) area : field;
		dialog.addWindowListener(new java.awt.event.WindowAdapter() {
			@Override
			public void windowOpened(java.awt.event.WindowEvent e) {
				focusTarget.requestFocusInWindow();
			}
		});

		dialog.setVisible(true);

		Object selected = pane.getValue();
		boolean ok = selected instanceof Integer && (Integer) selected == JOptionPane.OK_OPTION;
		String text = multiline ? area.getText() : field.getText();
		dialog.dispose();

		return ok ? text : null;
	}

	/** 与 libGDX TextField#setMaxLength 同口径的长度限制（按 UTF-16 单元计数）。 */
	private static class LengthFilter extends DocumentFilter {

		private final int max;

		LengthFilter(int max) {
			this.max = max <= 0 ? Integer.MAX_VALUE : max;
		}

		@Override
		public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr)
				throws BadLocationException {
			replace(fb, offset, 0, string, attr);
		}

		@Override
		public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
				throws BadLocationException {
			String add = text == null ? "" : text;
			int allowed = max - (fb.getDocument().getLength() - length);
			if (allowed <= 0) {
				return;
			}
			if (add.length() > allowed) {
				add = add.substring(0, allowed);
			}
			fb.replace(offset, length, add, attrs);
		}
	}
}