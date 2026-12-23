/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 本文件为模组新增：桌面端选文件对话框。
 * 原因：tinyfd 的原生文件框在 Windows 上取消/按键/关窗都会把游戏窗口搞掉，
 * 这里改用 Swing 的 JFileChooser（与 DesktopTextInputDialog 同一条路子）。
 *
 * 本类被 DesktopPlatformSupport 以反射方式调用：运行环境缺少 java.desktop 时
 * 只会在真正弹框时失败，不会拖垮整个游戏的类加载。
 */

package com.shatteredpixel.shatteredpixeldungeon.desktop;

import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.io.File;
import java.util.concurrent.atomic.AtomicReference;

public class DesktopFilePicker {

	/** 阻塞调用线程，弹出模态文件选择框；取消/异常返回 null。 */
	public static String show(final String title) {
		final AtomicReference<String> result = new AtomicReference<>(null);
		final AtomicReference<Throwable> error = new AtomicReference<>(null);
		try {
			SwingUtilities.invokeAndWait(new Runnable() {
				@Override
				public void run() {
					try {
						build(title, result);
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

	private static void build(String title, final AtomicReference<String> result) {
		final JFileChooser chooser = new JFileChooser();
		chooser.setDialogTitle(title == null ? "" : title);
		chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
		chooser.setFileFilter(new FileNameExtensionFilter("地图 JSON (*.json)", "json"));

		final JDialog dialog = new JDialog((java.awt.Frame) null, chooser.getDialogTitle(), true);
		dialog.setAlwaysOnTop(true);
		dialog.getContentPane().add(chooser);
		// JFileChooser 在对话框里点确定/取消时只发 ActionEvent，由这里关窗
		chooser.addActionListener(new java.awt.event.ActionListener() {
			@Override
			public void actionPerformed(java.awt.event.ActionEvent e) {
				if (JFileChooser.APPROVE_SELECTION.equals(e.getActionCommand())) {
					File f = chooser.getSelectedFile();
					if (f != null && f.isFile()) {
						result.set(f.getAbsolutePath());
					}
				}
				dialog.dispose();
			}
		});
		dialog.pack();
		dialog.setLocationRelativeTo(null);
		dialog.setVisible(true);
	}
}
