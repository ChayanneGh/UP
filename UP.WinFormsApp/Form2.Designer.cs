namespace UP.WinFormsApp
{
    partial class Form2
    {
        /// <summary>
        /// Required designer variable.
        /// </summary>
        private System.ComponentModel.IContainer components = null;

        /// <summary>
        /// Clean up any resources being used.
        /// </summary>
        /// <param name="disposing">true if managed resources should be disposed; otherwise, false.</param>
        protected override void Dispose(bool disposing)
        {
            if (disposing && (components != null))
            {
                components.Dispose();
            }
            base.Dispose(disposing);
        }

        #region Windows Form Designer generated code

        /// <summary>
        /// Required method for Designer support - do not modify
        /// the contents of this method with the code editor.
        /// </summary>
        private void InitializeComponent()
        {
            listBox1 = new ListBox();
            label1 = new Label();
            groupBox1 = new GroupBox();
            labelPlaca = new Label();
            textBox2 = new TextBox();
            labelUsuario = new Label();
            comboBoxUsuario = new ComboBox();
            labelEspacio = new Label();
            comboBoxEspacio = new ComboBox();
            button1 = new Button();
            groupBox2 = new GroupBox();
            groupBox3 = new GroupBox();
            button2 = new Button();
            textBox3 = new TextBox();
            groupBox4 = new GroupBox();
            button3 = new Button();
            textBox4 = new TextBox();
            listView1 = new ListView();
            groupBox1.SuspendLayout();
            groupBox2.SuspendLayout();
            groupBox3.SuspendLayout();
            groupBox4.SuspendLayout();
            SuspendLayout();
            // 
            // listBox1
            // 
            listBox1.FormattingEnabled = true;
            listBox1.Location = new Point(6, 28);
            listBox1.Name = "listBox1";
            listBox1.Size = new Size(436, 154);
            listBox1.TabIndex = 0;
            // 
            // label1
            // 
            label1.AutoSize = true;
            label1.Location = new Point(6, 0);
            label1.Name = "label1";
            label1.Size = new Size(127, 25);
            label1.TabIndex = 1;
            label1.Text = "Disponibilidad";
            label1.Click += label1_Click;
            // 
            // groupBox1
            // 
            groupBox1.Controls.Add(labelPlaca);
            groupBox1.Controls.Add(textBox2);
            groupBox1.Controls.Add(labelUsuario);
            groupBox1.Controls.Add(comboBoxUsuario);
            groupBox1.Controls.Add(labelEspacio);
            groupBox1.Controls.Add(comboBoxEspacio);
            groupBox1.Controls.Add(button1);
            groupBox1.Location = new Point(24, 235);
            groupBox1.Name = "groupBox1";
            groupBox1.Size = new Size(432, 290);
            groupBox1.TabIndex = 2;
            groupBox1.TabStop = false;
            groupBox1.Text = "Registrar entrada";
            groupBox1.Enter += groupBox1_Enter;
            // 
            // labelPlaca
            // 
            labelPlaca.AutoSize = true;
            labelPlaca.Location = new Point(20, 30);
            labelPlaca.Name = "labelPlaca";
            labelPlaca.Size = new Size(53, 25);
            labelPlaca.TabIndex = 0;
            labelPlaca.Text = "Placa";
            // 
            // textBox2
            // 
            textBox2.Location = new Point(20, 58);
            textBox2.Name = "textBox2";
            textBox2.PlaceholderText = "Ej. A123456";
            textBox2.Size = new Size(390, 31);
            textBox2.TabIndex = 1;
            // 
            // labelUsuario
            // 
            labelUsuario.AutoSize = true;
            labelUsuario.Location = new Point(20, 97);
            labelUsuario.Name = "labelUsuario";
            labelUsuario.Size = new Size(72, 25);
            labelUsuario.TabIndex = 2;
            labelUsuario.Text = "Usuario";
            // 
            // comboBoxUsuario
            // 
            comboBoxUsuario.DropDownStyle = ComboBoxStyle.DropDownList;
            comboBoxUsuario.FormattingEnabled = true;
            comboBoxUsuario.Location = new Point(20, 125);
            comboBoxUsuario.Name = "comboBoxUsuario";
            comboBoxUsuario.Size = new Size(390, 33);
            comboBoxUsuario.TabIndex = 3;
            // 
            // labelEspacio
            // 
            labelEspacio.AutoSize = true;
            labelEspacio.Location = new Point(20, 166);
            labelEspacio.Name = "labelEspacio";
            labelEspacio.Size = new Size(71, 25);
            labelEspacio.TabIndex = 4;
            labelEspacio.Text = "Espacio";
            // 
            // comboBoxEspacio
            // 
            comboBoxEspacio.DropDownStyle = ComboBoxStyle.DropDownList;
            comboBoxEspacio.FormattingEnabled = true;
            comboBoxEspacio.Location = new Point(20, 194);
            comboBoxEspacio.Name = "comboBoxEspacio";
            comboBoxEspacio.Size = new Size(390, 33);
            comboBoxEspacio.TabIndex = 5;
            // 
            // button1
            // 
            button1.BackColor = Color.SeaGreen;
            button1.ForeColor = Color.White;
            button1.Location = new Point(20, 237);
            button1.Name = "button1";
            button1.Size = new Size(180, 40);
            button1.TabIndex = 6;
            button1.Text = "Registrar entrada";
            button1.UseVisualStyleBackColor = false;
            button1.Click += button1_Click;
            // 
            // groupBox2
            // 
            groupBox2.Controls.Add(label1);
            groupBox2.Controls.Add(listBox1);
            groupBox2.Location = new Point(468, 241);
            groupBox2.Name = "groupBox2";
            groupBox2.Size = new Size(448, 203);
            groupBox2.TabIndex = 3;
            groupBox2.TabStop = false;
            groupBox2.Text = "groupBox2";
            // 
            // groupBox3
            // 
            groupBox3.Controls.Add(button2);
            groupBox3.Controls.Add(textBox3);
            groupBox3.Location = new Point(24, 28);
            groupBox3.Name = "groupBox3";
            groupBox3.Size = new Size(432, 203);
            groupBox3.TabIndex = 4;
            groupBox3.TabStop = false;
            groupBox3.Text = "Registra salida";
            groupBox3.Enter += groupBox3_Enter;
            // 
            // button2
            // 
            button2.Location = new Point(16, 96);
            button2.Name = "button2";
            button2.Size = new Size(112, 34);
            button2.TabIndex = 1;
            button2.Text = "Registra";
            button2.UseVisualStyleBackColor = true;
            // 
            // textBox3
            // 
            textBox3.Location = new Point(16, 48);
            textBox3.Name = "textBox3";
            textBox3.Size = new Size(150, 31);
            textBox3.TabIndex = 0;
            // 
            // groupBox4
            // 
            groupBox4.Controls.Add(button3);
            groupBox4.Controls.Add(textBox4);
            groupBox4.Controls.Add(listView1);
            groupBox4.Location = new Point(468, 28);
            groupBox4.Name = "groupBox4";
            groupBox4.Size = new Size(448, 207);
            groupBox4.TabIndex = 5;
            groupBox4.TabStop = false;
            groupBox4.Text = "Cofirma Reserva";
            groupBox4.Enter += groupBox4_Enter;
            // 
            // button3
            // 
            button3.Location = new Point(326, 80);
            button3.Name = "button3";
            button3.Size = new Size(110, 34);
            button3.TabIndex = 2;
            button3.Text = "Confirmar";
            button3.UseVisualStyleBackColor = true;
            // 
            // textBox4
            // 
            textBox4.Location = new Point(326, 42);
            textBox4.Name = "textBox4";
            textBox4.PlaceholderText = "ID reserva";
            textBox4.Size = new Size(110, 31);
            textBox4.TabIndex = 1;
            // 
            // listView1
            // 
            listView1.Location = new Point(7, 42);
            listView1.Name = "listView1";
            listView1.Size = new Size(313, 146);
            listView1.TabIndex = 0;
            listView1.UseCompatibleStateImageBehavior = false;
            listView1.SelectedIndexChanged += listView1_SelectedIndexChanged;
            // 
            // Form2
            // 
            AutoScaleDimensions = new SizeF(10F, 25F);
            AutoScaleMode = AutoScaleMode.Font;
            ClientSize = new Size(938, 545);
            Controls.Add(groupBox4);
            Controls.Add(groupBox2);
            Controls.Add(groupBox3);
            Controls.Add(groupBox1);
            Name = "Form2";
            Text = "Menu";
            groupBox1.ResumeLayout(false);
            groupBox1.PerformLayout();
            groupBox2.ResumeLayout(false);
            groupBox2.PerformLayout();
            groupBox3.ResumeLayout(false);
            groupBox3.PerformLayout();
            groupBox4.ResumeLayout(false);
            groupBox4.PerformLayout();
            ResumeLayout(false);
        }

        #endregion

        private ListBox listBox1;
        private Label label1;
        private GroupBox groupBox1;
        private GroupBox groupBox2;
        private GroupBox groupBox3;
        private GroupBox groupBox4;
        private Button button1;
        private ListView listView1;
        private Label labelPlaca;
        private TextBox textBox2;
        private Label labelUsuario;
        private ComboBox comboBoxUsuario;
        private Label labelEspacio;
        private ComboBox comboBoxEspacio;
        private Button button2;
        private TextBox textBox3;
        private TextBox textBox4;
        private Button button3;
    }
}